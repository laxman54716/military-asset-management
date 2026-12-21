package com.assetmanagement.dto;

import com.assetmanagement.enums.TransferStatus;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferDto {
    private Long id;
    private String transferReference;
    private Long sourceBaseId;
    private String sourceBaseCode;
    private String sourceBaseName;
    private Long destinationBaseId;
    private String destinationBaseCode;
    private String destinationBaseName;
    private Long equipmentTypeId;
    private String equipmentCode;
    private String equipmentName;
    private Integer quantity;
    private TransferStatus status;
    private String remarks;
    private Long initiatedById;
    private String initiatedByName;
    private Long approvedById;
    private String approvedByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
