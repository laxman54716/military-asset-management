package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.AuthResponse;
import com.assetmanagement.dto.LoginRequest;
import com.assetmanagement.dto.UserDto;
import com.assetmanagement.entity.User;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.UserRepository;
import com.assetmanagement.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthResponse login(LoginRequest request, String ipAddress) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException ex) {
            User attempted = userRepository.findByEmail(request.getEmail()).orElse(null);
            auditService.record(
                    attempted,
                    "LOGIN_FAILED",
                    "AUTH",
                    attempted != null ? attempted.getId() : null,
                    attempted != null ? attempted.getBase() : null,
                    null,
                    auditService.toJson(Map.of("email", request.getEmail())),
                    "Failed login attempt for email " + request.getEmail(),
                    ipAddress
            );
            throw ex;
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Long baseId = user.getBase() != null ? user.getBase().getId() : null;
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), baseId);

        auditService.record(
                user,
                "LOGIN_SUCCESS",
                "AUTH",
                user.getId(),
                user.getBase(),
                null,
                auditService.toJson(Map.of("role", user.getRole().name())),
                "User logged in successfully",
                ipAddress
        );

        return AuthResponse.builder()
                .token(token)
                .user(toUserDto(user))
                .build();
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new ResourceNotFoundException("No authenticated user found");
        }
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    public UserDto toUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .baseId(user.getBase() != null ? user.getBase().getId() : null)
                .baseCode(user.getBase() != null ? user.getBase().getBaseCode() : null)
                .baseName(user.getBase() != null ? user.getBase().getBaseName() : null)
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
