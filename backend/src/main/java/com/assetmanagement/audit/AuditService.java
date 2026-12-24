package com.assetmanagement.audit;

import com.assetmanagement.dto.AuditLogDto;
import com.assetmanagement.entity.AuditLog;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.repository.AuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public String toJson(Object value) {
        if (value == null) return null;
        if (value instanceof String s) return s;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(
            User user,
            String action,
            String entityType,
            Long entityId,
            Base base,
            String oldValues,
            String newValues,
            String description,
            String ipAddress
    ) {
        AuditLog entry = AuditLog.builder()
                .user(user)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .base(base)
                .oldValues(oldValues)
                .newValues(newValues)
                .description(description)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogDto> getAuditLogs(User currentUser, Long baseId, String action, String entityType, Pageable pageable) {
        if (currentUser.getRole() == Role.LOGISTICS_OFFICER) {
            throw new ForbiddenOperationException("Logistics Officers are not authorized to view system audit logs.");
        }

        Long effectiveBaseId = baseId;
        if (currentUser.getRole() == Role.BASE_COMMANDER) {
            if (currentUser.getBase() == null) {
                throw new ForbiddenOperationException("Base Commander has no assigned base.");
            }
            if (baseId != null && !baseId.equals(currentUser.getBase().getId())) {
                throw new ForbiddenOperationException("You can only view audit logs for your assigned base.");
            }
            effectiveBaseId = currentUser.getBase().getId();
        }

        String normalizedAction = (action != null && !action.isBlank()) ? action.trim() : null;
        String normalizedEntity = (entityType != null && !entityType.isBlank()) ? entityType.trim() : null;

        return auditLogRepository.findFiltered(effectiveBaseId, normalizedAction, normalizedEntity, pageable)
                .map(this::toDto);
    }

    public String extractIp(HttpServletRequest request) {
        if (request == null) return "unknown";
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private AuditLogDto toDto(AuditLog log) {
        return AuditLogDto.builder()
                .id(log.getId())
                .userId(log.getUser() != null ? log.getUser().getId() : null)
                .userName(log.getUser() != null ? log.getUser().getFullName() : "System")
                .userEmail(log.getUser() != null ? log.getUser().getEmail() : null)
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .baseId(log.getBase() != null ? log.getBase().getId() : null)
                .baseName(log.getBase() != null ? log.getBase().getBaseName() : "Global")
                .oldValues(log.getOldValues())
                .newValues(log.getNewValues())
                .description(log.getDescription())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
