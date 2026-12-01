package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.model.Bill;
import com.clinic.model.enums.BillStatus;
import com.clinic.model.enums.PaymentMethod;
import com.clinic.repository.IBillRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SqliteBillRepository implements IBillRepository {
    private static final String BASE_SELECT = """
            SELECT b.bill_id, b.appt_id, b.patient_id, p.name AS patient_name,
                   b.doctor_id, d.name AS doctor_name,
                   b.doctor_fee, b.clinic_charge, b.total_amount,
                   b.status, b.payment_method, b.paid_amount, b.created_at, b.paid_at
            FROM bills b
            JOIN patients p ON p.id = b.patient_id
            JOIN doctors d ON d.id = b.doctor_id
            """;

    private final DatabaseManager db;

    public SqliteBillRepository(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public List<Bill> findAll() {
        String sql = BASE_SELECT + " ORDER BY b.created_at DESC";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            return executeQuery(ps);
        } catch (SQLException e) {
            throw new IllegalStateException("Error listing bills: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Bill> findById(String billId) {
        String sql = BASE_SELECT + " WHERE b.bill_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding bill: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Bill> findByAppointmentId(String apptId) {
        String sql = BASE_SELECT + " WHERE b.appt_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apptId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error finding bill by appointment: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Bill> findByDateRange(LocalDate start, LocalDate end) {
        String sql = BASE_SELECT + " WHERE substr(b.created_at, 1, 10) >= ? AND substr(b.created_at, 1, 10) <= ? ORDER BY b.created_at DESC";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, start.toString());
            ps.setString(2, end.toString());
            return executeQuery(ps);
        } catch (SQLException e) {
            throw new IllegalStateException("Error querying bills by date range: " + e.getMessage(), e);
        }
    }

    @Override
    public Bill save(Bill b) {
        String sql = "INSERT INTO bills (bill_id, appt_id, patient_id, doctor_id, doctor_fee, clinic_charge, total_amount, status, payment_method, paid_amount, created_at, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.billId());
            ps.setString(2, b.apptId());
            ps.setString(3, b.patientId());
            ps.setString(4, b.doctorId());
            ps.setDouble(5, b.doctorFee());
            ps.setDouble(6, b.clinicCharge());
            ps.setDouble(7, b.totalAmount());
            ps.setString(8, b.status().name());
            ps.setString(9, b.paymentMethod() != null ? b.paymentMethod().name() : null);
            ps.setDouble(10, b.paidAmount());
            ps.setString(11, b.createdAt().toString());
            ps.setString(12, b.paidAt() != null ? b.paidAt().toString() : null);
            ps.executeUpdate();
            return findById(b.billId()).orElse(b);
        } catch (SQLException e) {
            throw new IllegalStateException("Error saving bill: " + e.getMessage(), e);
        }
    }

    @Override
    public void markPaid(String billId, PaymentMethod method, double paidAmount, LocalDateTime paidAt) {
        String sql = "UPDATE bills SET status = 'PAID', payment_method = ?, paid_amount = ?, paid_at = ? WHERE bill_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, method.name());
            ps.setDouble(2, paidAmount);
            ps.setString(3, paidAt.toString());
            ps.setString(4, billId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Error recording payment: " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        String sql = "SELECT bill_id FROM bills";
        int max = 1000;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                if (id != null && id.startsWith("BILL-")) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(5)));
                    } catch (NumberFormatException ignored) {}
                }
            }
            return "BILL-" + (max + 1);
        } catch (SQLException e) {
            throw new IllegalStateException("Error generating bill ID: " + e.getMessage(), e);
        }
    }

    private List<Bill> executeQuery(PreparedStatement ps) throws SQLException {
        List<Bill> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Bill mapRow(ResultSet rs) throws SQLException {
        String methodStr = rs.getString("payment_method");
        String paidAtStr = rs.getString("paid_at");
        return Bill.builder()
                .billId(rs.getString("bill_id"))
                .apptId(rs.getString("appt_id"))
                .patientId(rs.getString("patient_id"))
                .patientName(rs.getString("patient_name"))
                .doctorId(rs.getString("doctor_id"))
                .doctorName(rs.getString("doctor_name"))
                .doctorFee(rs.getDouble("doctor_fee"))
                .clinicCharge(rs.getDouble("clinic_charge"))
                .totalAmount(rs.getDouble("total_amount"))
                .status(BillStatus.valueOf(rs.getString("status")))
                .paymentMethod(methodStr != null && !methodStr.isBlank() ? PaymentMethod.valueOf(methodStr) : null)
                .paidAmount(rs.getDouble("paid_amount"))
                .createdAt(LocalDateTime.parse(rs.getString("created_at")))
                .paidAt(paidAtStr != null && !paidAtStr.isBlank() ? LocalDateTime.parse(paidAtStr) : null)
                .build();
    }
}
