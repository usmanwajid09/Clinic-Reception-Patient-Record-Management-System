package com.clinic.db;

import com.clinic.config.AppConfig;
import com.clinic.util.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Idempotent database seeder populating realistic Pakistani outpatient clinic records on first launch.
 */
public final class DataSeeder {
    private DataSeeder() {}

    public static void seedIfEmpty(DatabaseManager db) {
        try (Connection conn = db.getConnection()) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }

            conn.setAutoCommit(false);
            try {
                seedDoctors(conn);
                seedUsers(conn);
                seedPatients(conn);
                seedAppointmentsAndClinicalData(conn);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to seed initial clinic database: " + e.getMessage(), e);
        }
    }

    private static void seedDoctors(Connection conn) throws SQLException {
        String docSql = "INSERT INTO doctors (id, name, department, specialization, qualification, fee, availability_status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String daySql = "INSERT INTO doctor_working_days (doctor_id, day_name) VALUES (?, ?)";
        String slotSql = "INSERT INTO doctor_time_slots (doctor_id, time_slot) VALUES (?, ?)";

        Object[][] doctors = {
                {"DOC-101", "Dr. Muhammad Bilal", "Cardiology", "Interventional Cardiologist", "MBBS, FCPS (Cardiology)", 2500.0, "AVAILABLE",
                        List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"),
                        List.of("09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM", "11:00 AM")},
                {"DOC-102", "Dr. Ayesha Tariq", "Pediatrics", "Consultant Pediatrician", "MBBS, DCH, FCPS", 1800.0, "AVAILABLE",
                        List.of("MONDAY", "WEDNESDAY", "FRIDAY", "SATURDAY"),
                        List.of("10:00 AM", "10:30 AM", "11:00 AM", "02:00 PM", "02:30 PM")},
                {"DOC-103", "Dr. Usman Farooq", "General Medicine", "Internal Medicine Specialist", "MBBS, MCPS, MRCP", 1500.0, "AVAILABLE",
                        List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"),
                        List.of("09:00 AM", "09:30 AM", "02:00 PM", "02:30 PM", "03:00 PM")},
                {"DOC-104", "Dr. Sanaullah Malik", "Orthopedics", "Orthopedic Surgeon", "MBBS, MS (Orthopedics)", 2200.0, "ON_LEAVE",
                        List.of("TUESDAY", "THURSDAY", "SATURDAY"),
                        List.of("11:00 AM", "11:30 AM", "12:00 PM")},
                {"DOC-105", "Dr. Hira Mansoor", "Dermatology", "Consultant Dermatologist", "MBBS, FCPS (Dermatology)", 2000.0, "AVAILABLE",
                        List.of("MONDAY", "TUESDAY", "THURSDAY", "FRIDAY"),
                        List.of("02:00 PM", "02:30 PM", "03:00 PM", "03:30 PM")}
        };

        try (PreparedStatement dPs = conn.prepareStatement(docSql);
             PreparedStatement dayPs = conn.prepareStatement(daySql);
             PreparedStatement slotPs = conn.prepareStatement(slotSql)) {
            for (Object[] doc : doctors) {
                String docId = (String) doc[0];
                dPs.setString(1, docId);
                dPs.setString(2, (String) doc[1]);
                dPs.setString(3, (String) doc[2]);
                dPs.setString(4, (String) doc[3]);
                dPs.setString(5, (String) doc[4]);
                dPs.setDouble(6, (Double) doc[5]);
                dPs.setString(7, (String) doc[6]);
                dPs.executeUpdate();

                @SuppressWarnings("unchecked")
                List<String> days = (List<String>) doc[7];
                for (String day : days) {
                    dayPs.setString(1, docId);
                    dayPs.setString(2, day);
                    dayPs.executeUpdate();
                }

                @SuppressWarnings("unchecked")
                List<String> slots = (List<String>) doc[8];
                for (String slot : slots) {
                    slotPs.setString(1, docId);
                    slotPs.setString(2, slot);
                    slotPs.executeUpdate();
                }
            }
        }
    }

    private static void seedUsers(Connection conn) throws SQLException {
        String sql = "INSERT INTO users (id, full_name, username, password_hash, role, linked_doctor_id) VALUES (?, ?, ?, ?, ?, ?)";
        String defaultHash = PasswordHasher.hash("clinic123");

        Object[][] users = {
                {"USR-01", "Zainab Reception", "reception", defaultHash, "RECEPTIONIST", null},
                {"USR-02", "Dr. Muhammad Bilal", "dr.bilal", defaultHash, "DOCTOR", "DOC-101"},
                {"USR-03", "Dr. Ayesha Tariq", "dr.ayesha", defaultHash, "DOCTOR", "DOC-102"},
                {"USR-04", "Dr. Usman Farooq", "dr.usman", defaultHash, "DOCTOR", "DOC-103"},
                {"USR-05", "Admin Tariq Mahmood", "admin", defaultHash, "ADMINISTRATOR", null}
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] u : users) {
                ps.setString(1, (String) u[0]);
                ps.setString(2, (String) u[1]);
                ps.setString(3, (String) u[2]);
                ps.setString(4, (String) u[3]);
                ps.setString(5, (String) u[4]);
                ps.setString(6, (String) u[5]);
                ps.executeUpdate();
            }
        }
    }

    private static void seedPatients(Connection conn) throws SQLException {
        String sql = "INSERT INTO patients (id, name, dob, gender, phone, address, emergency_contact, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String now = LocalDateTime.now().toString();
        String[][] patients = {
                {"P-101", "Fatima Zahra", "1994-03-14", "Female", "0300-4512890", "House 18-A, Model Town, Lahore", "0301-9988771"},
                {"P-102", "Ahmed Raza Khan", "1986-08-22", "Male", "0321-8899123", "Flat 4, Gulberg III, Lahore", "0322-7766554"},
                {"P-103", "Sana Javed", "2001-11-05", "Female", "0333-4120987", "Street 9, DHA Phase 5, Lahore", "0334-1122334"},
                {"P-104", "Tariq Mehmood", "1972-01-30", "Male", "0345-6712345", "Block C, Johar Town, Lahore", "0345-6712000"},
                {"P-105", "Hamza Ali", "2016-06-19", "Male", "0312-5544332", "Sector Y, Bahria Town, Lahore", "0312-9900112"}
        };

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String[] p : patients) {
                ps.setString(1, p[0]);
                ps.setString(2, p[1]);
                ps.setString(3, p[2]);
                ps.setString(4, p[3]);
                ps.setString(5, p[4]);
                ps.setString(6, p[5]);
                ps.setString(7, p[6]);
                ps.setString(8, now);
                ps.executeUpdate();
            }
        }
    }

    private static void seedAppointmentsAndClinicalData(Connection conn) throws SQLException {
        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();
        String now = LocalDateTime.now().toString();

        String apptSql = "INSERT INTO appointments (appt_id, token_number, appointment_date, time_slot, patient_id, doctor_id, status, notes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Object[][] appts = {
                {"APT-1001", 1, today, "09:00 AM", "P-101", "DOC-101", "SCHEDULED", "Chest tightness follow-up", now},
                {"APT-1002", 2, today, "09:30 AM", "P-104", "DOC-101", "SCHEDULED", "Blood pressure review", now},
                {"APT-1003", 1, today, "10:00 AM", "P-105", "DOC-102", "SCHEDULED", "Seasonal fever & cough", now},
                {"APT-1004", 1, today, "09:00 AM", "P-102", "DOC-103", "COMPLETED", "Routine diabetes screening", now},
                {"APT-1005", 1, yesterday, "10:30 AM", "P-103", "DOC-101", "COMPLETED", "ECG & lipid check", now}
        };

        try (PreparedStatement ps = conn.prepareStatement(apptSql)) {
            for (Object[] a : appts) {
                ps.setString(1, (String) a[0]);
                ps.setInt(2, (Integer) a[1]);
                ps.setString(3, (String) a[2]);
                ps.setString(4, (String) a[3]);
                ps.setString(5, (String) a[4]);
                ps.setString(6, (String) a[5]);
                ps.setString(7, (String) a[6]);
                ps.setString(8, (String) a[7]);
                ps.setString(9, (String) a[8]);
                ps.executeUpdate();
            }
        }

        String consSql = "INSERT INTO consultations (consultation_id, appt_id, patient_id, doctor_id, symptoms, diagnosis, clinical_notes, is_locked, finalized_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(consSql)) {
            ps.setString(1, "CON-1001");
            ps.setString(2, "APT-1004");
            ps.setString(3, "P-102");
            ps.setString(4, "DOC-103");
            ps.setString(5, "Mild fatigue and elevated fasting glucose");
            ps.setString(6, "Type 2 Diabetes Mellitus (Controlled)");
            ps.setString(7, "Continue low-glycemic diet and daily 30-min walk.");
            ps.setInt(8, 1);
            ps.setString(9, now);
            ps.executeUpdate();

            ps.setString(1, "CON-1002");
            ps.setString(2, "APT-1005");
            ps.setString(3, "P-103");
            ps.setString(4, "DOC-101");
            ps.setString(5, "Occasional palpitations on exertion");
            ps.setString(6, "Benign Sinus Tachycardia");
            ps.setString(7, "Reduce caffeine intake; repeat ECG in 4 weeks.");
            ps.setInt(8, 1);
            ps.setString(9, LocalDateTime.now().minusDays(1).toString());
            ps.executeUpdate();
        }

        String rxSql = "INSERT INTO prescription_items (consultation_id, medicine_name, dosage, frequency, duration, instructions) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(rxSql)) {
            ps.setString(1, "CON-1001");
            ps.setString(2, "Glucophage");
            ps.setString(3, "500mg");
            ps.setString(4, "1-0-1 (Twice Daily)");
            ps.setString(5, "30 Days");
            ps.setString(6, "After meals");
            ps.executeUpdate();

            ps.setString(1, "CON-1002");
            ps.setString(2, "Concor");
            ps.setString(3, "2.5mg");
            ps.setString(4, "1-0-0 (Morning)");
            ps.setString(5, "14 Days");
            ps.setString(6, "Before breakfast");
            ps.executeUpdate();
        }

        String billSql = "INSERT INTO bills (bill_id, appt_id, patient_id, doctor_id, doctor_fee, clinic_charge, total_amount, status, payment_method, paid_amount, created_at, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(billSql)) {
            // Unpaid bill for APT-1004
            double docFee1 = 1500.0;
            double total1 = docFee1 + AppConfig.CLINIC_SERVICE_CHARGE;
            ps.setString(1, "BILL-1001");
            ps.setString(2, "APT-1004");
            ps.setString(3, "P-102");
            ps.setString(4, "DOC-103");
            ps.setDouble(5, docFee1);
            ps.setDouble(6, AppConfig.CLINIC_SERVICE_CHARGE);
            ps.setDouble(7, total1);
            ps.setString(8, "UNPAID");
            ps.setString(9, null);
            ps.setDouble(10, 0.0);
            ps.setString(11, now);
            ps.setString(12, null);
            ps.executeUpdate();

            // Paid bill for APT-1005
            double docFee2 = 2500.0;
            double total2 = docFee2 + AppConfig.CLINIC_SERVICE_CHARGE;
            ps.setString(1, "BILL-1002");
            ps.setString(2, "APT-1005");
            ps.setString(3, "P-103");
            ps.setString(4, "DOC-101");
            ps.setDouble(5, docFee2);
            ps.setDouble(6, AppConfig.CLINIC_SERVICE_CHARGE);
            ps.setDouble(7, total2);
            ps.setString(8, "PAID");
            ps.setString(9, "CARD");
            ps.setDouble(10, total2);
            ps.setString(11, LocalDateTime.now().minusDays(1).toString());
            ps.setString(12, LocalDateTime.now().minusDays(1).toString());
            ps.executeUpdate();
        }
    }
}
