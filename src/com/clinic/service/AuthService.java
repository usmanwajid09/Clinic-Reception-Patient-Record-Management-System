package com.clinic.service;

import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import com.clinic.repository.IUserRepository;
import com.clinic.util.PasswordHasher;
import com.clinic.validation.ValidationException;

import java.util.List;

public final class AuthService {
    private final IUserRepository userRepo;

    public AuthService(IUserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public User authenticate(String username, String rawPassword, UserRole expectedRole) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Username and password are required.");
        }
        User user = userRepo.findByUsername(username.trim())
                .orElseThrow(() -> new ValidationException("Invalid username or password."));
        if (!PasswordHasher.verify(rawPassword, user.passwordHash())) {
            throw new ValidationException("Invalid username or password.");
        }
        if (expectedRole != null && user.role() != expectedRole) {
            throw new ValidationException("Account '" + username + "' does not belong to the " + expectedRole.getDisplayName() + " portal.");
        }
        return user;
    }

    public List<User> getUsersByRole(UserRole role) {
        return userRepo.findByRole(role);
    }
}
