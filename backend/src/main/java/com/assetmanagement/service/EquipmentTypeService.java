package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.EquipmentTypeDto;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.repository.EquipmentTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipmentTypeService {

    private final EquipmentTypeRepository equipmentTypeRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<EquipmentTypeDto> getAllEquipmentTypes() {
        return equipmentTypeRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional
    public EquipmentTypeDto createEquipmentType(User currentUser, EquipmentTypeDto dto, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can register new equipment types.");
        }
        if (equipmentTypeRepository.existsByEquipmentCode(dto.getEquipmentCode().trim())) {
            throw new BadRequestException("Equipment code already exists: " + dto.getEquipmentCode());
        }
        EquipmentType saved = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode(dto.getEquipmentCode().trim().toUpperCase())
                .equipmentName(dto.getEquipmentName().trim())
                .category(dto.getCategory().trim())
                .description(dto.getDescription())
                .unitOfMeasure(dto.getUnitOfMeasure() != null && !dto.getUnitOfMeasure().isBlank() ? dto.getUnitOfMeasure().trim() : "Units")
                .build());

        auditService.record(currentUser, "EQUIPMENT_TYPE_CREATED", "EQUIPMENT_TYPE", saved.getId(), null,
                null, "{\"code\":\"" + saved.getEquipmentCode() + "\"}",
                "Registered equipment type " + saved.getEquipmentName(), ipAddress);

        return toDto(saved);
    }

    private EquipmentTypeDto toDto(EquipmentType e) {
        return EquipmentTypeDto.builder()
                .id(e.getId())
                .equipmentCode(e.getEquipmentCode())
                .equipmentName(e.getEquipmentName())
                .category(e.getCategory())
                .description(e.getDescription())
                .unitOfMeasure(e.getUnitOfMeasure())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
