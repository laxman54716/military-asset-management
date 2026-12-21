package com.assetmanagement.controller;

import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.DashboardSummaryDto;
import com.assetmanagement.dto.MovementBreakdownDto;
import com.assetmanagement.entity.User;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final AuthService authService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryDto>> getSummary(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        User currentUser = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.getSummary(currentUser, baseId, equipmentTypeId, startDate, endDate)
        ));
    }

    @GetMapping("/movements")
    public ResponseEntity<ApiResponse<MovementBreakdownDto>> getMovements(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        User currentUser = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.getMovementBreakdown(currentUser, baseId, equipmentTypeId, startDate, endDate)
        ));
    }

    @GetMapping("/recent-transactions")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getRecentTransactions(
            @RequestParam(required = false) Long baseId,
            @RequestParam(defaultValue = "10") int limit
    ) {
        User currentUser = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.getRecentTransactions(currentUser, baseId, limit)
        ));
    }
}
