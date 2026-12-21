package com.assetmanagement.dto;

import com.assetmanagement.enums.AssignmentStatus;
import lombok.Data;
import java.time.LocalDate;

@Data
public class AssignmentUpdateRequest {
    private AssignmentStatus status;
    private LocalDate returnDate;
}
