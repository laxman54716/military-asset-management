package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ExpenditureDto;
import com.assetmanagement.dto.ExpenditureRequest;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.Expenditure;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.EquipmentTypeRepository;
import com.assetmanagement.repository.ExpenditureRepository;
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
public class ExpenditureService {

    private final ExpenditureRepository expenditureRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenditureDto recordExpenditure(User currentUser, ExpenditureRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can record expenditures.");
        }
        accessControlService.assertBaseAccess(currentUser, req.getBaseId());

        Base base = baseRepository.findById(req.getBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        EquipmentType equip = equipmentTypeRepository.findById(req.getEquipmentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment type not found"));

        // Acquire PESSIMISTIC_WRITE lock on inventory_balances row before checking physical balance
        accountingService.ensureInventoryRowExists(base, equip);

        int availableBalance = accountingService.getCurrentPhysicalBalance(base.getId(), equip.getId());
        if (availableBalance < req.getQuantity()) {
            throw new BadRequestException(
                    "Expenditure exceeds available physical inventory at " + base.getBaseName() + ". Available: " + availableBalance
            );
        }

        String ref = ReferenceGenerator.nextReference("EXP");

        Expenditure saved = expenditureRepository.save(Expenditure.builder()
                .expenditureReference(ref)
                .base(base)
                .equipmentType(equip)
                .quantity(req.getQuantity())
                .expenditureDate(req.getExpenditureDate())
                .reason(req.getReason().trim())
                .recordedBy(currentUser)
                .build());

        auditService.record(
                currentUser,
                "EXPENDITURE_RECORDED",
                "EXPENDITURE",
                saved.getId(),
                base,
                null,
                auditService.toJson(Map.of("ref", ref, "qty", saved.getQuantity())),
                "Recorded expenditure " + ref + " (" + saved.getQuantity() + " x " + equip.getEquipmentName() + "): " + saved.getReason(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<ExpenditureDto> getExpenditures(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    ) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can view expenditures.");
        }
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        return expenditureRepository.findFiltered(effectiveBaseId, equipmentTypeId, startDate, endDate, pageable)
                .map(this::toDto);
    }

    private ExpenditureDto toDto(Expenditure e) {
        return ExpenditureDto.builder()
                .id(e.getId())
                .expenditureReference(e.getExpenditureReference())
                .baseId(e.getBase().getId())
                .baseName(e.getBase().getBaseName())
                .equipmentTypeId(e.getEquipmentType().getId())
                .equipmentCode(e.getEquipmentType().getEquipmentCode())
                .equipmentName(e.getEquipmentType().getEquipmentName())
                .quantity(e.getQuantity())
                .expenditureDate(e.getExpenditureDate())
                .reason(e.getReason())
                .recordedById(e.getRecordedBy().getId())
                .recordedByName(e.getRecordedBy().getFullName())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
