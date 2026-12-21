package com.assetmanagement.dto;

import com.assetmanagement.enums.Role;
import lombok.Data;

@Data
public class UserUpdateRequest {
    private String fullName;
    private Role role;
    private Long baseId;
    private Boolean active;
}
