package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.ExpenditureDto;
import com.assetmanagement.dto.ExpenditureRequest;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.ExpenditureService;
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
@RequestMapping("/api/expenditures")
@RequiredArgsConstructor
public class ExpenditureController {

    private final ExpenditureService expenditureService;
    private final AuthService authService;
    private final AuditService auditService;

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenditureDto>> recordExpenditure(
            @Valid @RequestBody ExpenditureRequest request,
            HttpServletRequest httpRequest
    ) {
        ExpenditureDto created = expenditureService.recordExpenditure(
                authService.getCurrentUser(), request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expenditure recorded and closing balance updated", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ExpenditureDto>>> getExpenditures(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ExpenditureDto> result = expenditureService.getExpenditures(
                authService.getCurrentUser(), baseId, equipmentTypeId, startDate, endDate, PageRequest.of(page, size)
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
