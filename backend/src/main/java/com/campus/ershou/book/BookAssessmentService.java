package com.campus.ershou.book;

import com.campus.ershou.auth.WhitelistService;
import com.campus.ershou.book.dto.BookPhotoRequest;
import com.campus.ershou.book.dto.CreateAssessmentRequest;
import com.campus.ershou.book.dto.InspectBookRequest;
import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.api.FieldErrorItem;
import com.campus.ershou.common.api.Paging;
import com.campus.ershou.common.file.FileService;
import com.campus.ershou.common.file.FileUrls;
import com.campus.ershou.common.util.ContactInfo;
import com.campus.ershou.common.util.ProhibitedText;
import com.campus.ershou.common.util.RedisKeys;
import com.campus.ershou.common.util.Times;
import com.campus.ershou.user.UserService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class BookAssessmentService {

    private static final int DAILY_LIMIT = 20;
    private static final List<String> ROLE_ORDER = List.of("COVER", "SPINE", "INNER", "COPYRIGHT");
    private static final Set<String> ADMIN_STATUS = Set.of("QUEUED", "RUNNING", "DONE", "NEED_RETAKE", "FAILED");

    private final BookMapper bookMapper;
    private final BookAssessmentWorker worker;
    private final UserService userService;
    private final FileService fileService;
    private final FileUrls fileUrls;
    private final StringRedisTemplate redis;
    private final TaskExecutor executor;
    private final TransactionTemplate transactions;
    private final WhitelistService whitelistService;

    public BookAssessmentService(
            BookMapper bookMapper,
            BookAssessmentWorker worker,
            UserService userService,
            FileService fileService,
            FileUrls fileUrls,
            StringRedisTemplate redis,
            @Qualifier("bookAssessmentExecutor") TaskExecutor executor,
            PlatformTransactionManager transactionManager,
            WhitelistService whitelistService
    ) {
        this.bookMapper = bookMapper;
        this.worker = worker;
        this.userService = userService;
        this.fileService = fileService;
        this.fileUrls = fileUrls;
        this.redis = redis;
        this.executor = executor;
        this.transactions = new TransactionTemplate(transactionManager);
        this.whitelistService = whitelistService;
    }

    public Map<String, Object> create(long sellerId, CreateAssessmentRequest request) {
        if (!"VERIFIED".equals(userService.requireUser(sellerId).getVerifyStatus())) {
            throw ApiException.of(ErrorCode.NOT_VERIFIED);
        }
        whitelistService.requireTrading(sellerId);
        if (!BookGrade.KINDS.contains(request.bookKind())) {
            throw ApiException.validation(List.of(new FieldErrorItem("bookKind", "书类不合法")));
        }
        if (request.title() != null && count(request.title()) < 2) {
            throw ApiException.validation(List.of(new FieldErrorItem("title", "书名长度为 2–30")));
        }
        if (ContactInfo.contains(request.title())) {
            throw ApiException.of(ErrorCode.CONTACT_INFO_NOT_ALLOWED);
        }
        if (ProhibitedText.contains(request.title())) {
            throw ApiException.of(ErrorCode.PROHIBITED_CONTENT, Map.of(
                    "fieldErrors", List.of(new FieldErrorItem("title", "内容包含禁售信息"))));
        }
        List<BookPhotoRequest> photos = ordered(request.photos(), request.bookKind(), sellerId);
        for (BookPhotoRequest photo : photos) {
            String reason = ImageQuality.rejectReason(fileService.readJpeg(photo.fileId()));
            if (reason != null) {
                throw ApiException.validation(List.of(new FieldErrorItem("photos", reason)));
            }
        }
        consumeDaily(sellerId);
        long id = transactions.execute(status -> insert(sellerId, request, photos));
        executor.execute(() -> worker.run(id));
        return view(id, false);
    }

    public Map<String, Object> get(long sellerId, long assessmentId) {
        userService.requireUser(sellerId);
        BookAssessment row = requireOwner(sellerId, assessmentId);
        return BookViews.assessment(row, bookMapper.listPhotos(assessmentId), bookMapper.listDefects(assessmentId), fileUrls, false);
    }

    public Map<String, Object> adminList(String status, Integer page, Integer size) {
        String normalized = normalizeStatus(status);
        int[] paging = Paging.page(page, size);
        List<Map<String, Object>> list = new ArrayList<>();
        for (BookAssessment row : bookMapper.adminList(normalized, paging[1], (paging[0] - 1) * paging[1])) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("assessmentId", row.getId());
            item.put("sellerId", row.getSellerId());
            item.put("status", row.getStatus());
            item.put("bookKind", row.getBookKind());
            item.put("grade", row.getGrade());
            item.put("confidence", row.getConfidence());
            item.put("lowConfidence", row.isLowConfidence());
            item.put("createdAt", Times.at(row.getCreatedAt()));
            item.put("inspectedAt", Times.at(row.getInspectedAt()));
            list.add(item);
        }
        return Paging.of(list, paging[0], paging[1], bookMapper.adminCount(normalized));
    }

    public Map<String, Object> adminGet(long assessmentId) {
        BookAssessment row = bookMapper.findAssessment(assessmentId);
        if (row == null) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        return BookViews.assessment(row, bookMapper.listPhotos(assessmentId), bookMapper.listDefects(assessmentId), fileUrls, true);
    }

    public Map<String, Object> inspect(long adminId, long assessmentId, InspectBookRequest request) {
        int length = count(request.note());
        if (length < 2 || length > 100) {
            throw ApiException.validation(List.of(new FieldErrorItem("note", "抽检说明为 2–100 字")));
        }
        if (bookMapper.inspect(assessmentId, adminId, request.note()) != 1) {
            BookAssessment row = bookMapper.findAssessment(assessmentId);
            if (row == null) {
                throw ApiException.of(ErrorCode.NOT_FOUND);
            }
            throw ApiException.of(ErrorCode.BOOK_ASSESSMENT_PENDING, "评估还没结束，不能抽检");
        }
        return adminGet(assessmentId);
    }

    private long insert(long sellerId, CreateAssessmentRequest request, List<BookPhotoRequest> photos) {
        BookAssessment row = new BookAssessment();
        row.setSellerId(sellerId);
        row.setBookKind(request.bookKind());
        row.setTitle(request.title());
        row.setStatus("QUEUED");
        bookMapper.insertAssessment(row);
        int sort = 0;
        for (BookPhotoRequest photo : photos) {
            bookMapper.insertPhoto(row.getId(), photo.fileId(), photo.role(), sort++);
        }
        return row.getId();
    }

    private Map<String, Object> view(long assessmentId, boolean admin) {
        BookAssessment row = bookMapper.findAssessment(assessmentId);
        return BookViews.assessment(row, bookMapper.listPhotos(assessmentId), bookMapper.listDefects(assessmentId), fileUrls, admin);
    }

    private BookAssessment requireOwner(long sellerId, long assessmentId) {
        BookAssessment row = bookMapper.findAssessment(assessmentId);
        if (row == null || row.getSellerId() == null || row.getSellerId() != sellerId) {
            throw ApiException.of(ErrorCode.NOT_FOUND);
        }
        return row;
    }

    private List<BookPhotoRequest> ordered(List<BookPhotoRequest> photos, String bookKind, long sellerId) {
        if (photos == null || photos.size() < 3 || photos.size() > 4) {
            throw ApiException.validation(List.of(new FieldErrorItem("photos", "需要封面、书脊、内页，教材另加版权页")));
        }
        Map<String, BookPhotoRequest> byRole = new LinkedHashMap<>();
        Set<String> files = new HashSet<>();
        for (BookPhotoRequest photo : photos) {
            if (!BookGrade.ROLES.contains(photo.role())) {
                throw ApiException.validation(List.of(new FieldErrorItem("photos", "照片角度不合法")));
            }
            if (!files.add(photo.fileId()) || byRole.put(photo.role(), photo) != null) {
                throw ApiException.validation(List.of(new FieldErrorItem("photos", "照片不能重复")));
            }
            fileService.requireUsable(photo.fileId(), sellerId, "GOODS");
        }
        if (!byRole.keySet().containsAll(BookGrade.CONTENT_ROLES)) {
            throw ApiException.validation(List.of(new FieldErrorItem("photos", "需要封面、书脊和内页")));
        }
        if ("TEXTBOOK".equals(bookKind) && !byRole.containsKey("COPYRIGHT")) {
            throw ApiException.validation(List.of(new FieldErrorItem("photos", "教材需要版权页")));
        }
        List<BookPhotoRequest> ordered = new ArrayList<>();
        for (String role : ROLE_ORDER) {
            if (byRole.containsKey(role)) {
                ordered.add(byRole.get(role));
            }
        }
        return ordered;
    }

    private void consumeDaily(long sellerId) {
        String day = LocalDate.now(Times.SHANGHAI).format(DateTimeFormatter.BASIC_ISO_DATE);
        Long count = redis.opsForValue().increment(RedisKeys.bookAssessCount(sellerId, day));
        long retry = secondsUntilEndOfDay();
        if (count != null && count == 1L) {
            redis.expire(RedisKeys.bookAssessCount(sellerId, day), Duration.ofSeconds(retry));
        }
        if (count != null && count > DAILY_LIMIT) {
            throw ApiException.aiQuota(retry);
        }
    }

    private static long secondsUntilEndOfDay() {
        ZonedDateTime now = ZonedDateTime.now(Times.SHANGHAI);
        ZonedDateTime end = now.toLocalDate().plusDays(1).atStartOfDay(Times.SHANGHAI);
        return Math.max(1, Duration.between(now, end).getSeconds());
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!ADMIN_STATUS.contains(normalized)) {
            throw ApiException.validation(List.of(new FieldErrorItem("status", "评估状态不合法")));
        }
        return normalized;
    }

    private static int count(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }
}
