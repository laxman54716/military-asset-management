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
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers(User currentUser) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can view all user accounts.");
        }
        return userRepository.findAll().stream().map(authService::toUserDto).toList();
    }

    @Transactional(readOnly = true)
    public List<UserDto> getUsersByBase(User currentUser, Long requestedBaseId) {
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.BASE_COMMANDER) {
            throw new ForbiddenOperationException("Only Administrators or Base Commanders can view base personnel.");
        }
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        List<User> users = (effectiveBaseId != null)
                ? userRepository.findByBaseIdAndActiveTrueOrderByFullNameAsc(effectiveBaseId)
                : userRepository.findByActiveTrueOrderByFullNameAsc();
        return users.stream().map(authService::toUserDto).toList();
    }

    @Transactional
    public UserDto createUser(User currentUser, UserCreateRequest req, String ipAddress) {
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only Administrators can create user accounts.");
        }

        String normalizedEmail = req.getEmail().trim().toLowerCase();
        validateEmailFormat(normalizedEmail, req.getRole());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("A user with this email already exists.");
        }

        if (req.getRole() == Role.ADMIN && userRepository.existsByRole(Role.ADMIN)) {
            throw new BadRequestException("Only 1 Administrator account is allowed in the system.");
        }

        Base assignedBase = null;
        if (req.getRole() != Role.ADMIN) {
            if (req.getBaseId() == null) {
                throw new BadRequestException("Base assignment is required for Base Commanders and Logistics Officers.");
            }
            assignedBase = baseRepository.findById(req.getBaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Base not found"));

            if (req.getRole() == Role.BASE_COMMANDER &&
                userRepository.existsByRoleAndBaseId(Role.BASE_COMMANDER, assignedBase.getId())) {
                throw new BadRequestException(assignedBase.getBaseName() + " already has an assigned Base Commander (only 1 commander per base is allowed).");
            }
        }

        User user = User.builder()
                .fullName(req.getFullName().trim())
                .email(normalizedEmail)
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

        Role targetRole = (req.getRole() != null) ? req.getRole() : target.getRole();
        Base targetBase = target.getBase();
        if (req.getBaseId() != null) {
            targetBase = baseRepository.findById(req.getBaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Base not found"));
        } else if (targetRole == Role.ADMIN) {
            targetBase = null;
        }

        if (targetRole == Role.ADMIN && userRepository.existsByRoleAndIdNot(Role.ADMIN, userId)) {
            throw new BadRequestException("Only 1 Administrator account is allowed in the system.");
        }
        if (targetRole == Role.BASE_COMMANDER) {
            if (targetBase == null) {
                throw new BadRequestException("Base assignment is required for a Base Commander.");
            }
            if (userRepository.existsByRoleAndBaseIdAndIdNot(Role.BASE_COMMANDER, targetBase.getId(), userId)) {
                throw new BadRequestException(targetBase.getBaseName() + " already has an assigned Base Commander (only 1 commander per base is allowed).");
            }
        }

        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            target.setFullName(req.getFullName().trim());
        }
        target.setRole(targetRole);
        target.setBase(targetBase);

        if (req.getActive() != null) {
            target.setActive(req.getActive());
        }

        User saved = userRepository.save(target);
        String newVal = "{\"role\":\"" + saved.getRole() + "\",\"active\":" + saved.getActive() + "}";

        auditService.record(currentUser, "USER_UPDATED", "USER", saved.getId(), saved.getBase(),
                oldVal, newVal, "Updated user " + saved.getEmail(), ipAddress);

        return authService.toUserDto(saved);
    }

    private void validateEmailFormat(String email, Role role) {
        if (!email.endsWith("@assetmanager.demo")) {
            throw new BadRequestException("Email must use the @assetmanager.demo domain.");
        }
        String localPart = email.substring(0, email.indexOf('@'));
        if (role == Role.ADMIN && !localPart.equals("admin")) {
            throw new BadRequestException("Admin email must follow format: admin@assetmanager.demo");
        }
        if (role == Role.BASE_COMMANDER && !localPart.matches("^commander\\.[a-z0-9-]+$")) {
            throw new BadRequestException("Commander email must follow format: commander.<base>@assetmanager.demo");
        }
        if (role == Role.LOGISTICS_OFFICER && !localPart.matches("^officer-[a-z0-9-]+\\.[a-z0-9-]+$")) {
            throw new BadRequestException("Officer email must follow format: officer-<name>.<base>@assetmanager.demo");
        }
    }
}
