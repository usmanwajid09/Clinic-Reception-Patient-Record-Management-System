package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Doctor;
import com.clinic.model.enums.DoctorAvailability;
import com.clinic.repository.IDoctorRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqliteDoctorRepository implements IDoctorRepository {
    private final DatabaseManager db;

    public SqliteDoctorRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public List<Doctor> findAll() {
        String sql = "SELECT id, name, department, specialization, qualification, fee, availability_status FROM doctors ORDER BY id";
        List<Doctor> list = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapDoctor(conn, rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Error listing doctors: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Doctor> findById(String id) {
        String sql = "SELECT id, name, department, specialization, qualification, fee, availability_status FROM doctors WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDoctor(conn, rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding doctor: " + e.getMessage(), e);
        }
    }

    @Override
    public Doctor save(Doctor d) {
        String sql = "INSERT INTO doctors (id, name, department, specialization, qualification, fee, availability_status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, d.id());
                    ps.setString(2, d.name());
                    ps.setString(3, d.department());
                    ps.setString(4, d.specialization());
                    ps.setString(5, d.qualification());
                    ps.setDouble(6, d.fee());
                    ps.setString(7, d.availabilityStatus().name());
                    ps.executeUpdate();
                }
                replaceSchedule(conn, d.id(), d.workingDays(), d.timeSlots());
                conn.commit();
                return d;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving doctor: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateSchedule(String doctorId, List<String> workingDays, List<String> timeSlots) {
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                replaceSchedule(conn, doctorId, workingDays, timeSlots);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error updating doctor schedule: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateAvailability(String doctorId, DoctorAvailability status) {
        String sql = "UPDATE doctors SET availability_status = ? WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, doctorId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error updating doctor availability: " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        String sql = "SELECT id FROM doctors";
        int max = 100;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.startsWith("DOC-")) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(4)));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return "DOC-" + (max + 1);
        } catch (SQLException e) {
            throw new IllegalStateException("Error generating doctor ID: " + e.getMessage(), e);
        }
    }

    private void replaceSchedule(Connection conn, String doctorId, List<String> workingDays, List<String> timeSlots) throws SQLException {
        try (PreparedStatement delDays = conn.prepareStatement("DELETE FROM doctor_working_days WHERE doctor_id = ?");
             PreparedStatement delSlots = conn.prepareStatement("DELETE FROM doctor_time_slots WHERE doctor_id = ?")) {
            delDays.setString(1, doctorId);
            delDays.executeUpdate();
            delSlots.setString(1, doctorId);
            delSlots.executeUpdate();
        }
        try (PreparedStatement insDay = conn.prepareStatement("INSERT INTO doctor_working_days (doctor_id, day_name) VALUES (?, ?)")) {
            for (String day : workingDays) {
                insDay.setString(1, doctorId);
                insDay.setString(2, day);
                insDay.executeUpdate();
            }
        }
        try (PreparedStatement insSlot = conn.prepareStatement("INSERT INTO doctor_time_slots (doctor_id, time_slot) VALUES (?, ?)")) {
            for (String slot : timeSlots) {
                insSlot.setString(1, doctorId);
                insSlot.setString(2, slot);
                insSlot.executeUpdate();
            }
        }
    }

    private Doctor mapDoctor(Connection conn, ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        List<String> days = loadStrings(conn, "SELECT day_name FROM doctor_working_days WHERE doctor_id = ?", id);
        List<String> slots = loadStrings(conn, "SELECT time_slot FROM doctor_time_slots WHERE doctor_id = ?", id);
        return new Doctor(
                id,
                rs.getString("name"),
                rs.getString("department"),
                rs.getString("specialization"),
                rs.getString("qualification"),
                rs.getDouble("fee"),
                DoctorAvailability.valueOf(rs.getString("availability_status")),
                days,
                slots
        );
    }

    private List<String> loadStrings(Connection conn, String sql, String doctorId) throws SQLException {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
            }
        }
        return list;
    }
}
