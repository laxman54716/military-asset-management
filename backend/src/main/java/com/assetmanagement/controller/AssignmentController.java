package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.AssignmentDto;
import com.assetmanagement.dto.AssignmentRequest;
import com.assetmanagement.dto.AssignmentUpdateRequest;
import com.assetmanagement.enums.AssignmentStatus;
import com.assetmanagement.service.AssignmentService;
import com.assetmanagement.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final AuthService authService;
    private final AuditService auditService;

    @PostMapping
    public ResponseEntity<ApiResponse<AssignmentDto>> createAssignment(
            @Valid @RequestBody AssignmentRequest request,
            HttpServletRequest httpRequest
    ) {
        AssignmentDto created = assignmentService.createAssignment(
                authService.getCurrentUser(), request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Asset assigned to personnel", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AssignmentDto>>> getAssignments(
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Long equipmentTypeId,
            @RequestParam(required = false) AssignmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<AssignmentDto> result = assignmentService.getAssignments(
                authService.getCurrentUser(), baseId, equipmentTypeId, status, PageRequest.of(page, size)
        );
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AssignmentDto>> updateAssignment(
            @PathVariable Long id,
            @RequestBody AssignmentUpdateRequest request,
            HttpServletRequest httpRequest
    ) {
        AssignmentDto updated = assignmentService.updateAssignment(
                authService.getCurrentUser(), id, request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.success("Assignment updated", updated));
    }
}
