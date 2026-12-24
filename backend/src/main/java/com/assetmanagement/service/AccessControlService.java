package com.assetmanagement.service;

import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.exception.ForbiddenOperationException;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class AccessControlService {

    /**
     * Ensures the authenticated user holds one of the allowed roles.
     */
    public void assertHasAnyRole(User currentUser, String message, Role... allowedRoles) {
        boolean match = Arrays.stream(allowedRoles).anyMatch(r -> r == currentUser.getRole());
        if (!match) {
            throw new ForbiddenOperationException(message);
        }
    }

    /**
     * Resolves the base scope for read queries.
     * ADMIN can view all bases (null) or filter by any specific baseId.
     * BASE_COMMANDER and LOGISTICS_OFFICER are strictly restricted to their assigned base.
     */
    public Long resolveEffectiveBaseId(User currentUser, Long requestedBaseId) {
        if (currentUser.getRole() == Role.ADMIN) {
            return requestedBaseId;
        }
        if (currentUser.getBase() == null) {
            throw new ForbiddenOperationException("Your account is not assigned to any base.");
        }
        Long assignedBaseId = currentUser.getBase().getId();
        if (requestedBaseId != null && !requestedBaseId.equals(assignedBaseId)) {
            throw new ForbiddenOperationException("Access denied: you cannot access records belonging to another base.");
        }
        return assignedBaseId;
    }

    /**
     * Verifies that a user can mutate inventory records for the specified target base.
     */
    public void assertBaseAccess(User currentUser, Long targetBaseId) {
        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }
        if (currentUser.getBase() == null || !currentUser.getBase().getId().equals(targetBaseId)) {
            throw new ForbiddenOperationException("Access denied: you can only perform this operation for your assigned base.");
        }
    }
}
