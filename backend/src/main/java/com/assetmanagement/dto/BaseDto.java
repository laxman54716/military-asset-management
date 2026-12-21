package com.assetmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaseDto {
    private Long id;
    @NotBlank(message = "Base code is required")
    private String baseCode;
    @NotBlank(message = "Base name is required")
    private String baseName;
    @NotBlank(message = "Location is required")
    private String location;
    private LocalDateTime createdAt;
}
