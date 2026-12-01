package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Patient;
import com.clinic.repository.IPatientRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqlitePatientRepository implements IPatientRepository {
    private final DatabaseManager db;

    public SqlitePatientRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public List<Patient> findAll() {
        String sql = "SELECT id, name, dob, gender, phone, address, emergency_contact FROM patients ORDER BY id";
        List<Patient> list = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error listing patients: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Patient> findById(String id) {
        String sql = "SELECT id, name, dob, gender, phone, address, emergency_contact FROM patients WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding patient: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Patient> search(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String pattern = "%" + query.trim().toLowerCase() + "%";
        String sql = """
                SELECT id, name, dob, gender, phone, address, emergency_contact
                FROM patients
                WHERE LOWER(id) LIKE ? OR LOWER(name) LIKE ? OR LOWER(phone) LIKE ?
                ORDER BY id
                """;
        List<Patient> list = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error searching patients: " + e.getMessage(), e);
        }
    }

    @Override
    public Patient save(Patient p) {
        String sql = "INSERT INTO patients (id, name, dob, gender, phone, address, emergency_contact, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.id());
            ps.setString(2, p.name());
            ps.setString(3, p.dob().toString());
            ps.setString(4, p.gender());
            ps.setString(5, p.phone());
            ps.setString(6, p.address());
            ps.setString(7, p.emergencyContact());
            ps.setString(8, LocalDateTime.now().toString());
            ps.executeUpdate();
            return p;
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving patient: " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Patient p) {
        String sql = "UPDATE patients SET name = ?, dob = ?, gender = ?, phone = ?, address = ?, emergency_contact = ? WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.name());
            ps.setString(2, p.dob().toString());
            ps.setString(3, p.gender());
            ps.setString(4, p.phone());
            ps.setString(5, p.address());
            ps.setString(6, p.emergencyContact());
            ps.setString(7, p.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error updating patient: " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        String sql = "SELECT id FROM patients";
        int max = 100;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.startsWith("P-")) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(2)));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return "P-" + (max + 1);
        } catch (SQLException e) {
            throw new IllegalStateException("Error generating patient ID: " + e.getMessage(), e);
        }
    }

    private Patient mapRow(ResultSet rs) throws SQLException {
        return new Patient(
                rs.getString("id"),
                rs.getString("name"),
                LocalDate.parse(rs.getString("dob")),
                rs.getString("gender"),
                rs.getString("phone"),
                rs.getString("address"),
                rs.getString("emergency_contact")
        );
    }
}
