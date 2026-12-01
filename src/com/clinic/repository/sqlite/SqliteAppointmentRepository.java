package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Appointment;
import com.clinic.model.enums.AppointmentStatus;
import com.clinic.repository.IAppointmentRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqliteAppointmentRepository implements IAppointmentRepository {
    private static final String BASE_SELECT = """
            SELECT a.appt_id, a.token_number, a.appointment_date, a.time_slot,
                   a.patient_id, p.name AS patient_name,
                   a.doctor_id, d.name AS doctor_name, d.department AS department,
                   a.status, a.notes
            FROM appointments a
            JOIN patients p ON p.id = a.patient_id
            JOIN doctors d ON d.id = a.doctor_id
            """;

    private final DatabaseManager db;

    public SqliteAppointmentRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public List<Appointment> findAll() {
        String sql = BASE_SELECT + " ORDER BY a.appointment_date DESC, a.token_number ASC";
        return queryList(sql);
    }

    @Override
    public Optional<Appointment> findById(String apptId) {
        String sql = BASE_SELECT + " WHERE a.appt_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apptId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Appointment> findByDoctorAndDate(String doctorId, LocalDate date) {
        String sql = BASE_SELECT + " WHERE a.doctor_id = ? AND a.appointment_date = ? ORDER BY a.token_number ASC";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            ps.setString(2, date.toString());
            return executeQuery(ps);
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding doctor queue: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Appointment> findByDateRange(LocalDate start, LocalDate end) {
        String sql = BASE_SELECT + " WHERE a.appointment_date >= ? AND a.appointment_date <= ? ORDER BY a.appointment_date DESC, a.token_number ASC";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, start.toString());
            ps.setString(2, end.toString());
            return executeQuery(ps);
        } catch (SQLException e) {
            throw new IllegalStateException("Error querying appointments by date range: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean existsActiveSlot(String doctorId, LocalDate date, String timeSlot, String excludeApptId) {
        String sql = """
                SELECT 1 FROM appointments
                WHERE doctor_id = ? AND appointment_date = ? AND time_slot = ?
                  AND status IN ('SCHEDULED', 'COMPLETED')
                  AND (? IS NULL OR appt_id <> ?)
                LIMIT 1
                """;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            ps.setString(2, date.toString());
            ps.setString(3, timeSlot);
            ps.setString(4, excludeApptId);
            ps.setString(5, excludeApptId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error checking slot availability: " + e.getMessage(), e);
        }
    }

    @Override
    public int nextTokenForDoctorDate(String doctorId, LocalDate date) {
        String sql = "SELECT COALESCE(MAX(token_number), 0) + 1 FROM appointments WHERE doctor_id = ? AND appointment_date = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            ps.setString(2, date.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error computing next token: " + e.getMessage(), e);
        }
    }

    @Override
    public Appointment save(Appointment a) {
        String sql = "INSERT INTO appointments (appt_id, token_number, appointment_date, time_slot, patient_id, doctor_id, status, notes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.apptId());
            ps.setInt(2, a.tokenNumber());
            ps.setString(3, a.appointmentDate().toString());
            ps.setString(4, a.timeSlot());
            ps.setString(5, a.patientId());
            ps.setString(6, a.doctorId());
            ps.setString(7, a.status().name());
            ps.setString(8, a.notes());
            ps.setString(9, LocalDateTime.now().toString());
            ps.executeUpdate();
            return findById(a.apptId()).orElse(a);
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateSchedule(String apptId, LocalDate newDate, String newTimeSlot, int newToken) {
        String sql = "UPDATE appointments SET appointment_date = ?, time_slot = ?, token_number = ?, status = 'SCHEDULED' WHERE appt_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newDate.toString());
            ps.setString(2, newTimeSlot);
            ps.setInt(3, newToken);
            ps.setString(4, apptId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error rescheduling appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateStatus(String apptId, AppointmentStatus status) {
        String sql = "UPDATE appointments SET status = ? WHERE appt_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, apptId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error updating appointment status: " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        String sql = "SELECT appt_id FROM appointments";
        int max = 1000;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.startsWith("APT-")) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(4)));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return "APT-" + (max + 1);
        } catch (SQLException e) {
            throw new IllegalStateException("Error generating appointment ID: " + e.getMessage(), e);
        }
    }

    private List<Appointment> queryList(String sql) {
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            return executeQuery(ps);
        } catch (SQLException e) {
            throw new IllegalStateException("Error listing appointments: " + e.getMessage(), e);
        }
    }

    private List<Appointment> executeQuery(PreparedStatement ps) throws SQLException {
        List<Appointment> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Appointment mapRow(ResultSet rs) throws SQLException {
        return new Appointment(
                rs.getString("appt_id"),
                rs.getInt("token_number"),
                LocalDate.parse(rs.getString("appointment_date")),
                rs.getString("time_slot"),
                rs.getString("patient_id"),
                rs.getString("patient_name"),
                rs.getString("doctor_id"),
                rs.getString("doctor_name"),
                rs.getString("department"),
                AppointmentStatus.valueOf(rs.getString("status")),
                rs.getString("notes")
        );
    }
}
