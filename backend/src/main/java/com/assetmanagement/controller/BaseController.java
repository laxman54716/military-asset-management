package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.BaseDto;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.BaseService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bases")
@RequiredArgsConstructor
public class BaseController {

    private final BaseService baseService;
    private final AuthService authService;
    private final AuditService auditService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<BaseDto>>> getAllBases() {
        return ResponseEntity.ok(ApiResponse.success(baseService.getAllBases()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BaseDto>> createBase(
            @Valid @RequestBody BaseDto dto,
            HttpServletRequest request
    ) {
        BaseDto created = baseService.createBase(authService.getCurrentUser(), dto, auditService.extractIp(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Base created", created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BaseDto>> getBaseById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(baseService.getBaseById(authService.getCurrentUser(), id)));
    }
}
