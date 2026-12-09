package com.campus.ershou.auth;

import com.campus.ershou.auth.dto.ImportWhitelistRequest;
import com.campus.ershou.auth.dto.WhitelistEntry;
import com.campus.ershou.common.api.ApiException;
import com.campus.ershou.common.api.ErrorCode;
import com.campus.ershou.common.api.FieldErrorItem;
import com.campus.ershou.common.api.Paging;
import com.campus.ershou.common.util.StudentNoHasher;
import com.campus.ershou.common.util.Times;
import com.campus.ershou.user.UserEntity;
import com.campus.ershou.user.UserService;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class WhitelistService {

    private final WhitelistMapper whitelistMapper;
    private final UserService userService;
    private final StudentNoHasher studentNoHasher;

    public WhitelistService(WhitelistMapper whitelistMapper, UserService userService, StudentNoHasher studentNoHasher) {
        this.whitelistMapper = whitelistMapper;
        this.userService = userService;
        this.studentNoHasher = studentNoHasher;
    }

    public Map<String, Object> importEntries(long adminId, ImportWhitelistRequest request) {
        if (request == null || request.entries() == null || request.entries().isEmpty() || request.entries().size() > 100) {
            throw ApiException.validation(List.of(new FieldErrorItem("entries", "一次导入 1–100 条")));
        }
        Set<String> seen = new HashSet<>();
        int inserted = 0;
        int updated = 0;
        for (WhitelistEntry entry : request.entries()) {
            String studentNo = entry == null || entry.studentNo() == null ? "" : entry.studentNo().trim();
            if (!studentNo.matches("\\d{6,20}")) {
                throw ApiException.validation(List.of(new FieldErrorItem("studentNo", "学号为 6–20 位数字")));
            }
            if (!seen.add(studentNo)) {
                throw ApiException.validation(List.of(new FieldErrorItem("entries", "同一次导入里学号不能重复")));
            }
            String name = blankToNull(entry.name(), 20, "name", "姓名为 1–20 字");
            String college = blankToNull(entry.college(), 40, "college", "学院为 1–40 字");
            String status = entry.status() == null || entry.status().isBlank() ? "ACTIVE" : entry.status().trim();
            if (!"ACTIVE".equals(status) && !"LEFT".equals(status)) {
                throw ApiException.validation(List.of(new FieldErrorItem("status", "状态只能是 ACTIVE 或 LEFT")));
            }
            WhitelistRow row = new WhitelistRow();
            row.setStudentNoHash(studentNoHasher.hash(studentNo));
            row.setStudentNoMasked(studentNoHasher.mask(studentNo));
            row.setName(name);
            row.setCollege(college);
            row.setStatus(status);
            row.setImportedBy(adminId);
            int changed = whitelistMapper.upsert(row);
            if (changed == 1) {
                inserted++;
            } else {
                updated++;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("received", request.entries().size());
        data.put("inserted", inserted);
        data.put("updated", updated);
        return data;
    }

    public Map<String, Object> list(String keyword, String status, Integer page, Integer size) {
        String normalized = null;
        if (status != null && !status.isBlank()) {
            normalized = status.trim();
            if (!"ACTIVE".equals(normalized) && !"LEFT".equals(normalized)) {
                throw ApiException.validation(List.of(new FieldErrorItem("status", "状态只能是 ACTIVE 或 LEFT")));
            }
        }
        String hash = null;
        String like = null;
        if (keyword != null && !keyword.isBlank()) {
            String raw = keyword.trim();
            if (raw.matches("\\d{6,20}")) {
                hash = studentNoHasher.hash(raw);
            } else if (raw.codePointCount(0, raw.length()) > 40) {
                throw ApiException.validation(List.of(new FieldErrorItem("keyword", "关键词过长")));
            } else {
                like = "%" + raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            }
        }
        int[] paging = Paging.page(page, size);
        List<Map<String, Object>> list = whitelistMapper.list(normalized, hash, like, paging[1], (paging[0] - 1) * paging[1])
                .stream()
                .map(this::view)
                .toList();
        return Paging.of(list, paging[0], paging[1], whitelistMapper.countFiltered(normalized, hash, like));
    }

    public void requireTrading(long userId) {
        if (whitelistMapper.count() == 0) {
            return;
        }
        UserEntity user = userService.requireUser(userId);
        WhitelistRow row = user.getStudentNoHash() == null ? null : whitelistMapper.findByHash(user.getStudentNoHash());
        if (row == null) {
            throw ApiException.of(ErrorCode.NOT_ON_WHITELIST);
        }
        if ("LEFT".equals(row.getStatus())) {
            throw ApiException.of(ErrorCode.LEFT_CAMPUS);
        }
    }

    private Map<String, Object> view(WhitelistRow row) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", row.getId());
        data.put("studentNoMasked", row.getStudentNoMasked());
        data.put("name", row.getName());
        data.put("college", row.getCollege());
        data.put("status", row.getStatus());
        data.put("updatedAt", Times.at(row.getUpdatedAt()));
        return data;
    }

    private static String blankToNull(String value, int max, String field, String message) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 1 || length > max) {
            throw ApiException.validation(List.of(new FieldErrorItem(field, message)));
        }
        return trimmed;
    }
}
