package com.campus.ershou.auth;

import com.campus.ershou.admin.AuditService;
import com.campus.ershou.auth.dto.ImportWhitelistRequest;
import com.campus.ershou.common.api.ApiResponse;
import com.campus.ershou.common.security.LoginAdmin;
import com.campus.ershou.common.web.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AdminWhitelistController {

    private final WhitelistService whitelistService;
    private final AuditService auditService;

    public AdminWhitelistController(WhitelistService whitelistService, AuditService auditService) {
        this.whitelistService = whitelistService;
        this.auditService = auditService;
    }

    @PostMapping("/api/admin/whitelist")
    public ApiResponse<Map<String, Object>> importEntries(
            @AuthenticationPrincipal LoginAdmin loginAdmin,
            @RequestBody ImportWhitelistRequest request,
            HttpServletRequest httpRequest
    ) {
        Map<String, Object> data = whitelistService.importEntries(loginAdmin.adminId(), request);
        auditService.record("ADMIN", "WHITELIST_IMPORT", loginAdmin.adminId(), null, ClientIp.resolve(httpRequest),
                "{\"received\":" + data.get("received") + ",\"inserted\":" + data.get("inserted") + ",\"updated\":" + data.get("updated") + "}");
        return ApiResponse.ok(data);
    }

    @GetMapping("/api/admin/whitelist")
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.ok(whitelistService.list(keyword, status, page, size));
    }
}
