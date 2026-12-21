package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.UserCreateRequest;
import com.assetmanagement.dto.UserDto;
import com.assetmanagement.dto.UserUpdateRequest;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BaseRepository baseRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers(User currentUser) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can view user accounts.");
        }
        return userRepository.findAll().stream().map(authService::toUserDto).toList();
    }

    @Transactional
    public UserDto createUser(User currentUser, UserCreateRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can create user accounts.");
        }
        if (userRepository.existsByEmail(req.getEmail().trim().toLowerCase())) {
            throw new BadRequestException("A user with this email already exists.");
        }
        Base assignedBase = null;
        if (req.getRole() != Role.ADMIN) {
            if (req.getBaseId() == null) {
                throw new BadRequestException("Base assignment is required for Base Commanders and Logistics Officers.");
            }
            assignedBase = baseRepository.findById(req.getBaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        } else if (req.getBaseId() != null) {
            assignedBase = baseRepository.findById(req.getBaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        }

        User user = User.builder()
                .fullName(req.getFullName().trim())
                .email(req.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole())
                .base(assignedBase)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        auditService.record(currentUser, "USER_CREATED", "USER", saved.getId(), assignedBase,
                null, "{\"email\":\"" + saved.getEmail() + "\",\"role\":\"" + saved.getRole() + "\"}",
                "Created user " + saved.getEmail() + " with role " + saved.getRole(), ipAddress);

        return authService.toUserDto(saved);
    }

    @Transactional
    public UserDto updateUser(User currentUser, Long userId, UserUpdateRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can update user roles or status.");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String oldVal = "{\"role\":\"" + target.getRole() + "\",\"active\":" + target.getActive() + "}";

        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            target.setFullName(req.getFullName().trim());
        }
        if (req.getRole() != null) {
            target.setRole(req.getRole());
        }
        if (req.getBaseId() != null) {
            Base base = baseRepository.findById(req.getBaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
            target.setBase(base);
        } else if (target.getRole() == Role.ADMIN && req.getRole() == Role.ADMIN) {
            target.setBase(null);
        }
        if (req.getActive() != null) {
            target.setActive(req.getActive());
        }

        User saved = userRepository.save(target);
        String newVal = "{\"role\":\"" + saved.getRole() + "\",\"active\":" + saved.getActive() + "}";

        auditService.record(currentUser, "USER_UPDATED", "USER", saved.getId(), saved.getBase(),
                oldVal, newVal, "Updated user " + saved.getEmail(), ipAddress);

        return authService.toUserDto(saved);
    }
}
