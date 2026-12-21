package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.PurchaseDto;
import com.assetmanagement.dto.PurchaseRequest;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.PurchaseService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/purchases")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseService purchaseService;
    private final AuthService authService;
    private final AuditService auditService;

    @PostMapping
    public ResponseEntity<ApiResponse<PurchaseDto>> createPurchase(
            @Valid @RequestBody PurchaseRequest request,
            HttpServletRequest httpRequest
    ) {
        PurchaseDto created = purchaseService.createPurchase(
                authService.getCurrentUser(), request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Purchase recorded and inventory updated", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<PurchaseDto>>> getPurchases(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PurchaseDto> result = purchaseService.getPurchases(
                authService.getCurrentUser(), baseId, equipmentTypeId, startDate, endDate, PageRequest.of(page, size)
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
