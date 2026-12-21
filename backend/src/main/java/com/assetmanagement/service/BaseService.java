package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.BaseDto;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.BaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BaseService {

    private final BaseRepository baseRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<BaseDto> getAllBases() {
        return baseRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public BaseDto getBaseById(User currentUser, Long id) {
        if (currentUser.getRole() != Role.ADMIN) {
            if (currentUser.getBase() == null || !currentUser.getBase().getId().equals(id)) {
                throw new ForbiddenOperationException("You can only view details of your assigned base.");
            }
        }
        Base base = baseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Base not found with id: " + id));
        return toDto(base);
    }

    @Transactional
    public BaseDto createBase(User currentUser, BaseDto dto, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can create bases.");
        }
        if (baseRepository.existsByBaseCode(dto.getBaseCode().trim())) {
            throw new BadRequestException("Base code already exists: " + dto.getBaseCode());
        }
        Base saved = baseRepository.save(Base.builder()
                .baseCode(dto.getBaseCode().trim().toUpperCase())
                .baseName(dto.getBaseName().trim())
                .location(dto.getLocation().trim())
                .build());

        auditService.record(currentUser, "BASE_CREATED", "BASE", saved.getId(), saved,
                null, "{\"baseCode\":\"" + saved.getBaseCode() + "\"}",
                "Created base " + saved.getBaseName(), ipAddress);
        return toDto(saved);
    }

    private BaseDto toDto(Base b) {
        return BaseDto.builder()
                .id(b.getId())
                .baseCode(b.getBaseCode())
                .baseName(b.getBaseName())
                .location(b.getLocation())
                .createdAt(b.getCreatedAt())
                .build();
    }
}
