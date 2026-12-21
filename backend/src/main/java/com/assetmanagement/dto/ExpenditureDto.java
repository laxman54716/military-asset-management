package com.assetmanagement.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenditureDto {
    private Long id;
    private String expenditureReference;
    private Long baseId;
    private String baseName;
    private Long equipmentTypeId;
    private String equipmentCode;
    private String equipmentName;
    private Integer quantity;
    private LocalDate expenditureDate;
    private String reason;
    private Long recordedById;
    private String recordedByName;
    private LocalDateTime createdAt;
}
