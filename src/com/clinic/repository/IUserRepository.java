package com.clinic.repository;

import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import java.util.List;
import java.util.Optional;

public interface IUserRepository {
    Optional<User> findByUsername(String username);
    List<User> findByRole(UserRole role);
    List<User> findAll();
}
