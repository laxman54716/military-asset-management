package com.assetmanagement.dto;

import com.assetmanagement.enums.AssignmentStatus;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentDto {
    private Long id;
    private String assignmentReference;
    private Long baseId;
    private String baseName;
    private Long equipmentTypeId;
    private String equipmentCode;
    private String equipmentName;
    private String personnelName;
    private Integer quantity;
    private LocalDate assignmentDate;
    private LocalDate returnDate;
    private AssignmentStatus status;
    private Long assignedById;
    private String assignedByName;
    private LocalDateTime createdAt;
}
