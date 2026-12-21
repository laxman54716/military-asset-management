package com.assetmanagement.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;

@Data
public class AssignmentRequest {
    @NotNull(message = "Base is required")
    private Long baseId;

    @NotNull(message = "Equipment type is required")
    private Long equipmentTypeId;

    @NotBlank(message = "Personnel name is required")
    private String personnelName;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be greater than zero")
    private Integer quantity;

    @NotNull(message = "Assignment date is required")
    private LocalDate assignmentDate;

    private LocalDate returnDate;
}
