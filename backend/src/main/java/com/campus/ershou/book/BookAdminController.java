package com.campus.ershou.book;

import com.campus.ershou.admin.AuditService;
import com.campus.ershou.book.dto.InspectBookRequest;
import com.campus.ershou.common.api.ApiResponse;
import com.campus.ershou.common.security.LoginAdmin;
import com.campus.ershou.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class BookAdminController {

    private final BookAssessmentService assessments;
    private final AuditService auditService;

    public BookAdminController(BookAssessmentService assessments, AuditService auditService) {
        this.assessments = assessments;
        this.auditService = auditService;
    }

    @GetMapping("/api/admin/book-assessments")
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.ok(assessments.adminList(status, page, size));
    }

    @GetMapping("/api/admin/book-assessments/{assessmentId}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable long assessmentId) {
        return ApiResponse.ok(assessments.adminGet(assessmentId));
    }

    @PostMapping("/api/admin/book-assessments/{assessmentId}/inspect")
    public ApiResponse<Map<String, Object>> inspect(
            @AuthenticationPrincipal LoginAdmin loginAdmin,
            @PathVariable long assessmentId,
            @Valid @RequestBody InspectBookRequest request,
            HttpServletRequest httpRequest
    ) {
        Map<String, Object> data = assessments.inspect(loginAdmin.adminId(), assessmentId, request);
        auditService.record("ADMIN", "BOOK_INSPECT", loginAdmin.adminId(), null, ClientIp.resolve(httpRequest),
                "{\"assessmentId\":" + assessmentId + "}");
        return ApiResponse.ok(data);
    }
}
