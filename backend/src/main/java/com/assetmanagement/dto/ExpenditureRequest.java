package com.assetmanagement.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

@Data
public class ExpenditureRequest {
    @NotNull(message = "Base is required")
    private Long baseId;

    @NotNull(message = "Equipment type is required")
    private Long equipmentTypeId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be greater than zero")
    private Integer quantity;

    @NotNull(message = "Expenditure date is required")
    private LocalDate expenditureDate;

    @NotBlank(message = "Reason is required")
    private String reason;
}
