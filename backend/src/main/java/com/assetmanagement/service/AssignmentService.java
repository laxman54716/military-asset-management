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
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.AssignmentRepository;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.EquipmentTypeRepository;
import com.assetmanagement.util.ReferenceGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentDto createAssignment(User currentUser, AssignmentRequest req, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "Only Administrators or Base Commanders can assign assets.",
                Role.ADMIN, Role.BASE_COMMANDER
        );
        accessControlService.assertBaseAccess(currentUser, req.getBaseId());

        Base base = baseRepository.findById(req.getBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        EquipmentType equip = equipmentTypeRepository.findById(req.getEquipmentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment type not found"));

        // Acquire PESSIMISTIC_WRITE lock on inventory_balances row before checking assignable stock
        accountingService.ensureInventoryRowExists(base, equip);

        int assignable = accountingService.getAvailableToAssign(base.getId(), equip.getId());
        if (assignable < req.getQuantity()) {
            throw new BadRequestException(
                    "Assignment exceeds assignable inventory at " + base.getBaseName() + ". Available to assign: " + Math.max(0, assignable)
            );
        }

        String ref = ReferenceGenerator.nextReference("ASN");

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
                auditService.toJson(Map.of("ref", ref, "personnel", saved.getPersonnelName(), "qty", saved.getQuantity())),
                "Assigned " + saved.getQuantity() + " x " + equip.getEquipmentName() + " to " + saved.getPersonnelName(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional
    public AssignmentDto updateAssignment(User currentUser, Long id, AssignmentUpdateRequest req, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "Only Administrators or Base Commanders can update assignments.",
                Role.ADMIN, Role.BASE_COMMANDER
        );
        Assignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        accessControlService.assertBaseAccess(currentUser, assignment.getBase().getId());

        if (assignment.getStatus() == AssignmentStatus.RETURNED) {
            throw new BadRequestException("Returned assignments cannot be modified.");
        }
        if (req.getStatus() != AssignmentStatus.RETURNED) {
            throw new BadRequestException("Invalid assignment transition. Active assignments can only transition to RETURNED.");
        }
        if (req.getReturnDate() != null && req.getReturnDate().isBefore(assignment.getAssignmentDate())) {
            throw new BadRequestException("Return date cannot be earlier than assignment date.");
        }

        String oldVal = auditService.toJson(Map.of(
                "status", assignment.getStatus().name(),
                "returnDate", String.valueOf(assignment.getReturnDate())
        ));

        assignment.setStatus(AssignmentStatus.RETURNED);
        assignment.setReturnDate(req.getReturnDate() != null ? req.getReturnDate() : LocalDate.now());

        Assignment saved = assignmentRepository.save(assignment);
        String newVal = auditService.toJson(Map.of(
                "status", saved.getStatus().name(),
                "returnDate", String.valueOf(saved.getReturnDate())
        ));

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
        accessControlService.assertHasAnyRole(
                currentUser,
                "Only Administrators or Base Commanders can view assignments.",
                Role.ADMIN, Role.BASE_COMMANDER
        );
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
