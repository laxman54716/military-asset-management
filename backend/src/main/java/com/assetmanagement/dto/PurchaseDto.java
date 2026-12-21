package com.assetmanagement.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseDto {
    private Long id;
    private String purchaseReference;
    private Long baseId;
    private String baseCode;
    private String baseName;
    private Long equipmentTypeId;
    private String equipmentCode;
    private String equipmentName;
    private String category;
    private Integer quantity;
    private LocalDate purchaseDate;
    private String supplierName;
    private String remarks;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
}
