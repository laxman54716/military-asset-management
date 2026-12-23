package com.assetmanagement.controller;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.ApiResponse;
import com.assetmanagement.dto.UserCreateRequest;
import com.assetmanagement.dto.UserDto;
import com.assetmanagement.dto.UserUpdateRequest;
import com.assetmanagement.service.AuthService;
import com.assetmanagement.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthService authService;
    private final AuditService auditService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserDto>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(userService.getAllUsers(authService.getCurrentUser())));
    }

    @GetMapping("/by-base")
    public ResponseEntity<ApiResponse<List<UserDto>>> getUsersByBase(@RequestParam(required = false) Long baseId) {
        return ResponseEntity.ok(ApiResponse.success(userService.getUsersByBase(authService.getCurrentUser(), baseId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserDto>> createUser(
            @Valid @RequestBody UserCreateRequest request,
            HttpServletRequest httpRequest
    ) {
        UserDto created = userService.createUser(
                authService.getCurrentUser(), request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("User account created", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDto>> updateUser(
            @PathVariable Long id,
            @RequestBody UserUpdateRequest request,
            HttpServletRequest httpRequest
    ) {
        UserDto updated = userService.updateUser(
                authService.getCurrentUser(), id, request, auditService.extractIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.success("User account updated", updated));
    }
}
