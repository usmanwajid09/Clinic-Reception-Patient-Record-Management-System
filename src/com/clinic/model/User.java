package com.clinic.model;

import com.clinic.model.enums.UserRole;
import java.util.Objects;

/**
 * Authenticated clinic staff account with RBAC role and optional linked clinician ID.
 */
public record User(
        String id,
        String fullName,
        String username,
        String passwordHash,
        UserRole role,
        String linkedDoctorId
) {
    public User {
        Objects.requireNonNull(id, "User ID cannot be null");
        Objects.requireNonNull(fullName, "Full name cannot be null");
        Objects.requireNonNull(username, "Username cannot be null");
        Objects.requireNonNull(passwordHash, "Password hash cannot be null");
        Objects.requireNonNull(role, "User role cannot be null");
    }

    @Override
    public String toString() {
        return fullName + " (" + role.getDisplayName() + ")";
    }
}
