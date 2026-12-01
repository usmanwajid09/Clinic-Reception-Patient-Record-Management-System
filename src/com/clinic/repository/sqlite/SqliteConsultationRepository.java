package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Consultation;
import com.clinic.model.PrescriptionItem;
import com.clinic.model.VisitHistoryRecord;
import com.clinic.repository.IConsultationRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class SqliteConsultationRepository implements IConsultationRepository {
    private final DatabaseManager db;

    public SqliteConsultationRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public Optional<Consultation> findByAppointmentId(String apptId) {
        String sql = "SELECT consultation_id, appt_id, patient_id, doctor_id, symptoms, diagnosis, clinical_notes, is_locked, finalized_at FROM consultations WHERE appt_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apptId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                String consId = rs.getString("consultation_id");
                List<PrescriptionItem> rxItems = loadRxItems(conn, consId);
                String finStr = rs.getString("finalized_at");
                return Optional.of(Consultation.builder()
                        .consultationId(consId)
                        .apptId(rs.getString("appt_id"))
                        .patientId(rs.getString("patient_id"))
                        .doctorId(rs.getString("doctor_id"))
                        .symptoms(rs.getString("symptoms"))
                        .diagnosis(rs.getString("diagnosis"))
                        .clinicalNotes(rs.getString("clinical_notes"))
                        .locked(rs.getInt("is_locked") == 1)
                        .finalizedAt(finStr != null && !finStr.isBlank() ? LocalDateTime.parse(finStr) : null)
                        .prescriptionItems(rxItems)
                        .build());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding consultation: " + e.getMessage(), e);
        }
    }

    @Override
    public List<VisitHistoryRecord> findPatientVisitHistory(String patientId) {
        String sql = """
                SELECT c.consultation_id, COALESCE(c.finalized_at, a.appointment_date) AS visit_dt,
                       d.name AS doctor_name, d.department, c.symptoms, c.diagnosis
                FROM consultations c
                JOIN appointments a ON a.appt_id = c.appt_id
                JOIN doctors d ON d.id = c.doctor_id
                WHERE c.patient_id = ?
                ORDER BY visit_dt DESC
                """;
        List<VisitHistoryRecord> records = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String consId = rs.getString("consultation_id");
                    List<PrescriptionItem> items = loadRxItems(conn, consId);
                    String rxSummary = items.isEmpty()
                            ? "No medications prescribed"
                            : items.stream()
                                    .map(i -> i.medicineName() + " " + i.dosage() + " (" + i.frequency() + ", " + i.duration() + ")")
                                    .collect(Collectors.joining("; "));
                    String dt = rs.getString("visit_dt");
                    if (dt != null && dt.length() > 16) {
                        dt = dt.substring(0, 16).replace('T', ' ');
                    }
                    records.add(new VisitHistoryRecord(
                            dt,
                            rs.getString("doctor_name"),
                            rs.getString("department"),
                            rs.getString("symptoms"),
                            rs.getString("diagnosis"),
                            rxSummary
                    ));
                }
            }
            return records;
        } catch (SQLException e) {
            throw new IllegalStateException("Error loading visit history: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveOrFinalize(Consultation c) {
        String upsertSql = """
                INSERT INTO consultations (consultation_id, appt_id, patient_id, doctor_id, symptoms, diagnosis, clinical_notes, is_locked, finalized_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(appt_id) DO UPDATE SET
                    symptoms = excluded.symptoms,
                    diagnosis = excluded.diagnosis,
                    clinical_notes = excluded.clinical_notes,
                    is_locked = excluded.is_locked,
                    finalized_at = excluded.finalized_at
                """;
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
                    ps.setString(1, c.consultationId());
                    ps.setString(2, c.apptId());
                    ps.setString(3, c.patientId());
                    ps.setString(4, c.doctorId());
                    ps.setString(5, c.symptoms());
                    ps.setString(6, c.diagnosis());
                    ps.setString(7, c.clinicalNotes());
                    ps.setInt(8, c.isLocked() ? 1 : 0);
                    ps.setString(9, c.finalizedAt() != null ? c.finalizedAt().toString() : null);
                    ps.executeUpdate();
                }

                try (PreparedStatement del = conn.prepareStatement("DELETE FROM prescription_items WHERE consultation_id = ?")) {
                    del.setString(1, c.consultationId());
                    del.executeUpdate();
                }

                String insRx = "INSERT INTO prescription_items (consultation_id, medicine_name, dosage, frequency, duration, instructions) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement psRx = conn.prepareStatement(insRx)) {
                    for (PrescriptionItem item : c.prescriptionItems()) {
                        psRx.setString(1, c.consultationId());
                        psRx.setString(2, item.medicineName());
                        psRx.setString(3, item.dosage());
                        psRx.setString(4, item.frequency());
                        psRx.setString(5, item.duration());
                        psRx.setString(6, item.instructions());
                        psRx.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving consultation: " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        String sql = "SELECT consultation_id FROM consultations";
        int max = 1000;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.startsWith("CON-")) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(4)));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return "CON-" + (max + 1);
        } catch (SQLException e) {
            throw new IllegalStateException("Error generating consultation ID: " + e.getMessage(), e);
        }
    }

    private List<PrescriptionItem> loadRxItems(Connection conn, String consultationId) throws SQLException {
        String sql = "SELECT medicine_name, dosage, frequency, duration, instructions FROM prescription_items WHERE consultation_id = ? ORDER BY id";
        List<PrescriptionItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PrescriptionItem(
                            rs.getString("medicine_name"),
                            rs.getString("dosage"),
                            rs.getString("frequency"),
                            rs.getString("duration"),
                            rs.getString("instructions")
                    ));
                }
            }
        }
        return list;
    }
}
