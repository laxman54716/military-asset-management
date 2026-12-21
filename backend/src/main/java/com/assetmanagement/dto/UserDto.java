package com.assetmanagement.dto;

import com.assetmanagement.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Long baseId;
    private String baseCode;
    private String baseName;
    private Boolean active;
    private LocalDateTime createdAt;
}
