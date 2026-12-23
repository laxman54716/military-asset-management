package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.AssignmentDto;
import com.assetmanagement.dto.AssignmentRequest;
import com.assetmanagement.dto.AssignmentUpdateRequest;
import com.assetmanagement.entity.Assignment;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.AssignmentStatus;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.AssignmentRepository;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.EquipmentTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional
    public AssignmentDto createAssignment(User currentUser, AssignmentRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can assign assets.");
        }
        accessControlService.assertBaseAccess(currentUser, req.getBaseId());

        Base base = baseRepository.findById(req.getBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        EquipmentType equip = equipmentTypeRepository.findById(req.getEquipmentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment type not found"));

        int assignable = accountingService.getAvailableToAssign(base.getId(), equip.getId());
        if (assignable < req.getQuantity()) {
            throw new BadRequestException(
                    "Assignment exceeds assignable inventory at " + base.getBaseName() + ". Available to assign: " + Math.max(0, assignable)
            );
        }

        String ref = "ASN-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Assignment saved = assignmentRepository.save(Assignment.builder()
                .assignmentReference(ref)
                .base(base)
                .equipmentType(equip)
                .personnelName(req.getPersonnelName().trim())
                .quantity(req.getQuantity())
                .assignmentDate(req.getAssignmentDate())
                .returnDate(req.getReturnDate())
                .status(AssignmentStatus.ASSIGNED)
                .assignedBy(currentUser)
                .build());

        auditService.record(
                currentUser,
                "ASSIGNMENT_CREATED",
                "ASSIGNMENT",
                saved.getId(),
                base,
                null,
                "{\"ref\":\"" + ref + "\",\"personnel\":\"" + saved.getPersonnelName() + "\",\"qty\":" + saved.getQuantity() + "}",
                "Assigned " + saved.getQuantity() + " x " + equip.getEquipmentName() + " to " + saved.getPersonnelName(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional
    public AssignmentDto updateAssignment(User currentUser, Long id, AssignmentUpdateRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can update assignments.");
        }
        Assignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        accessControlService.assertBaseAccess(currentUser, assignment.getBase().getId());

        if (assignment.getStatus() == AssignmentStatus.RETURNED) {
            throw new BadRequestException("Returned assignments cannot be modified.");
        }
        if (req.getReturnDate() != null && req.getReturnDate().isBefore(assignment.getAssignmentDate())) {
            throw new BadRequestException("Return date cannot be earlier than assignment date.");
        }

        String oldVal = "{\"status\":\"" + assignment.getStatus() + "\",\"returnDate\":\"" + assignment.getReturnDate() + "\"}";

        if (req.getStatus() != null) {
            assignment.setStatus(req.getStatus());
            if (req.getStatus() == AssignmentStatus.RETURNED && assignment.getReturnDate() == null && req.getReturnDate() == null) {
                assignment.setReturnDate(LocalDate.now());
            }
        }
        if (req.getReturnDate() != null) {
            assignment.setReturnDate(req.getReturnDate());
        }

        Assignment saved = assignmentRepository.save(assignment);
        String newVal = "{\"status\":\"" + saved.getStatus() + "\",\"returnDate\":\"" + saved.getReturnDate() + "\"}";

        auditService.record(
                currentUser,
                "ASSIGNMENT_UPDATED",
                "ASSIGNMENT",
                saved.getId(),
                saved.getBase(),
                oldVal,
                newVal,
                "Updated assignment " + saved.getAssignmentReference() + " to " + saved.getStatus(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<AssignmentDto> getAssignments(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            AssignmentStatus status,
            Pageable pageable
    ) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can view assignments.");
        }
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        return assignmentRepository.findFiltered(effectiveBaseId, equipmentTypeId, status, pageable)
                .map(this::toDto);
    }

    private AssignmentDto toDto(Assignment a) {
        return AssignmentDto.builder()
                .id(a.getId())
                .assignmentReference(a.getAssignmentReference())
                .baseId(a.getBase().getId())
                .baseName(a.getBase().getBaseName())
                .equipmentTypeId(a.getEquipmentType().getId())
                .equipmentCode(a.getEquipmentType().getEquipmentCode())
                .equipmentName(a.getEquipmentType().getEquipmentName())
                .personnelName(a.getPersonnelName())
                .quantity(a.getQuantity())
                .assignmentDate(a.getAssignmentDate())
                .returnDate(a.getReturnDate())
                .status(a.getStatus())
                .assignedById(a.getAssignedBy().getId())
                .assignedByName(a.getAssignedBy().getFullName())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
