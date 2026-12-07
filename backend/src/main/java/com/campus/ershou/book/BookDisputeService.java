package com.campus.ershou.book;

import com.campus.ershou.admin.AuditService;
import com.campus.ershou.ai.AiCompletionClient;
import com.campus.ershou.ai.AiPart;
import com.campus.ershou.book.dto.BookDisputeRequest;
import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.api.FieldErrorItem;
import com.campus.ershou.common.file.FileService;
import com.campus.ershou.common.util.ContactInfo;
import com.campus.ershou.common.util.Times;
import com.campus.ershou.im.NotificationService;
import com.campus.ershou.order.OrderMapper;
import com.campus.ershou.order.OrderRecord;
import com.campus.ershou.user.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BookDisputeService {

    private static final String SYSTEM = """
            你只对照纸质书的成色声明和补充照片，给出建议。只输出 JSON。
            suggestion 只能是 MATCH、MISMATCH、INSUFFICIENT。
            basis 用 10 到 80 字说明理由。不要改价，不要承诺退款，不要写成平台终裁。
            照片看不清或对不上声明时用 INSUFFICIENT。
            """;

    private final BookMapper bookMapper;
    private final OrderMapper orderMapper;
    private final UserService userService;
    private final FileService fileService;
    private final BookSnapshotService snapshots;
    private final AiCompletionClient client;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public BookDisputeService(
            BookMapper bookMapper,
            OrderMapper orderMapper,
            UserService userService,
            FileService fileService,
            BookSnapshotService snapshots,
            AiCompletionClient client,
            ObjectMapper objectMapper,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.bookMapper = bookMapper;
        this.orderMapper = orderMapper;
        this.userService = userService;
        this.fileService = fileService;
        this.snapshots = snapshots;
        this.client = client;
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public Map<String, Object> open(long userId, long orderId, BookDisputeRequest request, String ip) {
        if (!"VERIFIED".equals(userService.requireUser(userId).getVerifyStatus())) {
            throw ApiException.of(ErrorCode.NOT_VERIFIED);
        }
        OrderRecord order = requireParty(userId, orderId, ip);
        if (!"COMPLETED".equals(order.getStatus()) || order.getCompletedAt() == null) {
            throw ApiException.of(ErrorCode.ORDER_STATUS_INVALID, "交接完成后才能提出成色异议");
        }
        if (LocalDateTime.now(Times.SHANGHAI).isAfter(order.getCompletedAt().plusDays(7))) {
            throw ApiException.of(ErrorCode.BOOK_DISPUTE_WINDOW);
        }
        if (bookMapper.findSnapshot(orderId) == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND, "没有可对照的成色快照");
        }
        int length = count(request.description());
        if (length < 2 || length > 300) {
            throw ApiException.validation(List.of(new FieldErrorItem("description", "说明为 2–300 字")));
        }
        if (ContactInfo.contains(request.description())) {
            throw ApiException.of(ErrorCode.CONTACT_INFO_NOT_ALLOWED);
        }
        List<String> evidence = evidence(userId, request.evidenceFileIds());
        Suggestion suggestion = evidence.isEmpty()
                ? new Suggestion("INSUFFICIENT", "没有补充照片，无法对照实物")
                : readSuggestion(orderId, evidence);
        BookDisputeRow row = new BookDisputeRow();
        row.setOrderId(orderId);
        row.setOpenerId(userId);
        row.setDescription(request.description());
        row.setSuggestion(suggestion.code());
        row.setBasis(suggestion.basis());
        try {
            bookMapper.insertDispute(row);
        } catch (DuplicateKeyException ex) {
            throw ApiException.of(ErrorCode.CONFLICT, "该订单已有成色异议");
        }
        for (int i = 0; i < evidence.size(); i++) {
            bookMapper.insertDisputeFile(row.getId(), evidence.get(i), i);
        }
        String content = "建议：" + BookGrade.suggestionLabel(suggestion.code()) + "。这不是平台终裁。";
        notificationService.notify(order.getBuyerId(), "BOOK_CONDITION", "成色异议已记录", content, "ORDER", orderId);
        notificationService.notify(order.getSellerId(), "BOOK_CONDITION", "成色异议已记录", content, "ORDER", orderId);
        auditService.record("BUSINESS", "BOOK_DISPUTE", null, userId, ip,
                "{\"orderId\":" + orderId + ",\"suggestion\":\"" + suggestion.code() + "\"}");
        return view(bookMapper.findDispute(orderId));
    }

    public Map<String, Object> get(long userId, long orderId, String ip) {
        userService.requireUser(userId);
        requireParty(userId, orderId, ip);
        BookDisputeRow row = bookMapper.findDispute(orderId);
        if (row == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        return view(row);
    }

    public Map<String, Object> stored(long orderId) {
        BookDisputeRow row = bookMapper.findDispute(orderId);
        return row == null ? null : view(row);
    }

    private Suggestion readSuggestion(long orderId, List<String> evidence) {
        Map<String, Object> snapshot = snapshots.view(orderId);
        List<AiPart> parts = new ArrayList<>();
        parts.add(AiPart.text("成色声明：" + snapshot.get("grade")
                + "，来源：" + snapshot.get("gradeSource")
                + "。瑕疵：" + snapshot.get("defects")));
        for (String fileId : evidence) {
            byte[] jpeg = fileService.readJpeg(fileId);
            if (jpeg != null && jpeg.length > 0) {
                parts.add(AiPart.jpeg(jpeg));
            }
        }
        JsonNode node = object(client.complete(SYSTEM, parts, 300).orElse(null));
        if (node == null) {
            return new Suggestion("INSUFFICIENT", "现有照片不足以判断是否相符");
        }
        String code = text(node, "suggestion");
        String basis = textRaw(node, "basis");
        if (!"MATCH".equals(code) && !"MISMATCH".equals(code) && !"INSUFFICIENT".equals(code)) {
            return new Suggestion("INSUFFICIENT", "现有照片不足以判断是否相符");
        }
        if (basis == null || count(basis) < 10 || ContactInfo.contains(basis)) {
            basis = "现有照片不足以判断是否相符";
            code = "INSUFFICIENT";
        }
        if (count(basis) > 80) {
            basis = basis.substring(0, basis.offsetByCodePoints(0, 80));
        }
        return new Suggestion(code, basis);
    }

    private Map<String, Object> view(BookDisputeRow row) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("disputeId", row.getId());
        data.put("orderId", row.getOrderId());
        data.put("suggestion", row.getSuggestion());
        data.put("suggestionLabel", BookGrade.suggestionLabel(row.getSuggestion()));
        data.put("basis", row.getBasis());
        data.put("description", row.getDescription());
        data.put("evidenceFileIds", bookMapper.listDisputeFiles(row.getId()));
        data.put("snapshot", snapshots.view(row.getOrderId()));
        data.put("disclaimer", "这是对照建议，不是平台终裁，也不改价、不退款");
        data.put("createdAt", Times.at(row.getCreatedAt()));
        return data;
    }

    private OrderRecord requireParty(long userId, long orderId, String ip) {
        OrderRecord order = orderMapper.findById(orderId);
        if (order == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        boolean party = order.getBuyerId() != null && (order.getBuyerId() == userId || order.getSellerId() == userId);
        if (!party) {
            auditService.record("SECURITY", "ACCESS_DENIED", null, userId, ip, "{\"orderId\":" + orderId + "}");
            throw ApiException.of(ErrorCode.FORBIDDEN);
        }
        return order;
    }

    private List<String> evidence(long userId, List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        if (raw.size() > 6) {
            throw ApiException.validation(List.of(new FieldErrorItem("evidenceFileIds", "补充照片最多 6 张")));
        }
        List<String> ids = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String item : raw) {
            String id = item == null ? "" : item.trim();
            if (id.isEmpty() || !seen.add(id)) {
                throw ApiException.validation(List.of(new FieldErrorItem("evidenceFileIds", "补充照片不能重复")));
            }
            fileService.requireUsable(id, userId, "EVIDENCE");
            ids.add(id);
        }
        return ids;
    }

    private JsonNode object(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(trimmed.substring(start, end + 1));
            return node != null && node.isObject() ? node : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        String value = textRaw(node, field);
        return value == null ? null : value.toUpperCase();
    }

    private static String textRaw(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual()) {
            return null;
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private static int count(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }

    private record Suggestion(String code, String basis) {
    }
}
