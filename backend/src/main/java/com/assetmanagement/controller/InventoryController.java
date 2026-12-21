package com.assetmanagement.controller;

import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.InventoryBalanceDto;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.InventoryAccountingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryAccountingService accountingService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryBalanceDto>>> getInventory(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                accountingService.getInventoryBalances(authService.getCurrentUser(), baseId, equipmentTypeId, startDate, endDate)
        ));
    }

    @GetMapping("/{baseId}")
    public ResponseEntity<ApiResponse<List<InventoryBalanceDto>>> getInventoryByBase(
            @PathVariable Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                accountingService.getInventoryBalances(authService.getCurrentUser(), baseId, equipmentTypeId, startDate, endDate)
        ));
    }

    @GetMapping("/balances")
    public ResponseEntity<ApiResponse<List<InventoryBalanceDto>>> getBalances(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                accountingService.getInventoryBalances(authService.getCurrentUser(), baseId, equipmentTypeId, startDate, endDate)
        ));
    }
}
