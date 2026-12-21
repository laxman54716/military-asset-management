package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.AuditLogDto;
import com.assetmanagement.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditService auditService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AuditLogDto>>> getAuditLogs(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        Page<AuditLogDto> logs = auditService.getAuditLogs(
                authService.getCurrentUser(), baseId, action, entityType, PageRequest.of(page, size)
        );
        return ResponseEntity.ok(ApiResponse.success(logs));
    }
}
