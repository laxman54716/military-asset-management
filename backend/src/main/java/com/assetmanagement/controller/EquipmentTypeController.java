package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.EquipmentTypeDto;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.EquipmentTypeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/equipment-types")
@RequiredArgsConstructor
public class EquipmentTypeController {

    private final EquipmentTypeService equipmentTypeService;
    private final AuthService authService;
    private final AuditService auditService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EquipmentTypeDto>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(equipmentTypeService.getAllEquipmentTypes()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EquipmentTypeDto>> create(
            @Valid @RequestBody EquipmentTypeDto dto,
            HttpServletRequest request
    ) {
        EquipmentTypeDto created = equipmentTypeService.createEquipmentType(
                authService.getCurrentUser(), dto, auditService.extractIp(request)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Equipment type registered", created));
    }
}
