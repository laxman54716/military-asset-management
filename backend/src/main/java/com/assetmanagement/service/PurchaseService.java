package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.PurchaseDto;
import com.assetmanagement.dto.PurchaseRequest;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.Purchase;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.EquipmentTypeRepository;
import com.assetmanagement.repository.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional
    public PurchaseDto createPurchase(User currentUser, PurchaseRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.LOGISTICS_OFFICER) {
            throw new ForbiddenOperationException("Only Administrators or Logistics Officers can record purchases.");
        }
        accessControlService.assertBaseAccess(currentUser, req.getBaseId());

        Base base = baseRepository.findById(req.getBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        EquipmentType equip = equipmentTypeRepository.findById(req.getEquipmentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment type not found"));

        accountingService.ensureInventoryRowExists(base, equip);

        String ref = "PUR-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Purchase saved = purchaseRepository.save(Purchase.builder()
                .purchaseReference(ref)
                .base(base)
                .equipmentType(equip)
                .quantity(req.getQuantity())
                .purchaseDate(req.getPurchaseDate())
                .supplierName(req.getSupplierName().trim())
                .remarks(req.getRemarks())
                .createdBy(currentUser)
                .build());

        auditService.record(
                currentUser,
                "PURCHASE_CREATED",
                "PURCHASE",
                saved.getId(),
                base,
                null,
                "{\"ref\":\"" + ref + "\",\"equipment\":\"" + equip.getEquipmentCode() + "\",\"qty\":" + saved.getQuantity() + "}",
                "Recorded purchase " + ref + " (" + saved.getQuantity() + " x " + equip.getEquipmentName() + ")",
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<PurchaseDto> getPurchases(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    ) {
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        return purchaseRepository.findFiltered(effectiveBaseId, equipmentTypeId, startDate, endDate, pageable)
                .map(this::toDto);
    }

    private PurchaseDto toDto(Purchase p) {
        return PurchaseDto.builder()
                .id(p.getId())
                .purchaseReference(p.getPurchaseReference())
                .baseId(p.getBase().getId())
                .baseCode(p.getBase().getBaseCode())
                .baseName(p.getBase().getBaseName())
                .equipmentTypeId(p.getEquipmentType().getId())
                .equipmentCode(p.getEquipmentType().getEquipmentCode())
                .equipmentName(p.getEquipmentType().getEquipmentName())
                .category(p.getEquipmentType().getCategory())
                .quantity(p.getQuantity())
                .purchaseDate(p.getPurchaseDate())
                .supplierName(p.getSupplierName())
                .remarks(p.getRemarks())
                .createdById(p.getCreatedBy().getId())
                .createdByName(p.getCreatedBy().getFullName())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
