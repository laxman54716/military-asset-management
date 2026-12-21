package com.assetmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentTypeDto {
    private Long id;
    @NotBlank(message = "Equipment code is required")
    private String equipmentCode;
    @NotBlank(message = "Equipment name is required")
    private String equipmentName;
    @NotBlank(message = "Category is required")
    private String category;
    private String description;
    private String unitOfMeasure;
    private LocalDateTime createdAt;
}
