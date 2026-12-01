package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.User;
import com.clinic.model.enums.UserRole;
import com.clinic.repository.IUserRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqliteUserRepository implements IUserRepository {
    private final DatabaseManager db;

    public SqliteUserRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, full_name, username, password_hash, role, linked_doctor_id FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error querying user by username: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findByRole(UserRole role) {
        String sql = "SELECT id, full_name, username, password_hash, role, linked_doctor_id FROM users WHERE role = ? ORDER BY id";
        List<User> list = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error querying users by role: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT id, full_name, username, password_hash, role, linked_doctor_id FROM users ORDER BY id";
        List<User> list = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error listing users: " + e.getMessage(), e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getString("id"),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("password_hash"),
                UserRole.valueOf(rs.getString("role")),
                rs.getString("linked_doctor_id")
        );
    }
}
