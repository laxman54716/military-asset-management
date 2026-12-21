package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.TransferDto;
import com.assetmanagement.dto.TransferRequest;
import com.assetmanagement.enums.TransferStatus;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.TransferService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;
    private final AuthService authService;
    private final AuditService auditService;

    @PostMapping
    public ResponseEntity<ApiResponse<TransferDto>> initiateTransfer(
            @Valid @RequestBody TransferRequest request,
            HttpServletRequest httpRequest
    ) {
        TransferDto created = transferService.initiateTransfer(
                authService.getCurrentUser(), request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Transfer initiated with status PENDING", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<TransferDto>>> getTransfers(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<TransferDto> result = transferService.getTransfers(
                authService.getCurrentUser(), baseId, equipmentTypeId, status, PageRequest.of(page, size)
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<TransferDto>> approveTransfer(
            @PathVariable Long id,
            HttpServletRequest httpRequest
    ) {
        TransferDto updated = transferService.approveTransfer(
                authService.getCurrentUser(), id, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.success("Transfer approved", updated));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<TransferDto>> completeTransfer(
            @PathVariable Long id,
            HttpServletRequest httpRequest
    ) {
        TransferDto updated = transferService.completeTransfer(
                authService.getCurrentUser(), id, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.success("Transfer completed and base balances updated", updated));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<TransferDto>> cancelTransfer(
            @PathVariable Long id,
            HttpServletRequest httpRequest
    ) {
        TransferDto updated = transferService.cancelTransfer(
                authService.getCurrentUser(), id, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.success("Transfer cancelled", updated));
    }
}
