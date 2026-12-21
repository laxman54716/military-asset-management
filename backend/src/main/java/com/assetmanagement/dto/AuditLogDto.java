package com.assetmanagement.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogDto {
    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String action;
    private String entityType;
    private Long entityId;
    private Long baseId;
    private String baseName;
    private String oldValues;
    private String newValues;
    private String description;
    private String ipAddress;
    private LocalDateTime createdAt;
}
