package com.clinic.db;

import com.clinic.config.AppConfig;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Thread-safe Singleton managing SQLite JDBC connections and relational schema initialization.
 */
public final class DatabaseManager {
    private static volatile DatabaseManager instance;
    private final String jdbcUrl;

    private DatabaseManager(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        ensureParentDirectory(jdbcUrl);
        initializeSchema();
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager(AppConfig.DEFAULT_DB_URL);
                }
            }
        }
        return instance;
    }

    /**
     * Creates an isolated DatabaseManager instance for automated tests.
     */
    public static DatabaseManager createForUrl(String jdbcUrl) {
        return new DatabaseManager(jdbcUrl);
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    private void ensureParentDirectory(String url) {
        if (url != null && url.startsWith("jdbc:sqlite:")) {
            String path = url.substring("jdbc:sqlite:".length());
            if (!":memory:".equals(path)) {
                File file = new File(path);
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
            }
        }
    }

    private void initializeSchema() {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS doctors (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    department TEXT NOT NULL,
                    specialization TEXT NOT NULL,
                    qualification TEXT NOT NULL,
                    fee REAL NOT NULL,
                    availability_status TEXT NOT NULL
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS doctor_working_days (
                    doctor_id TEXT NOT NULL,
                    day_name TEXT NOT NULL,
                    PRIMARY KEY (doctor_id, day_name),
                    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS doctor_time_slots (
                    doctor_id TEXT NOT NULL,
                    time_slot TEXT NOT NULL,
                    PRIMARY KEY (doctor_id, time_slot),
                    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE CASCADE
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id TEXT PRIMARY KEY,
                    full_name TEXT NOT NULL,
                    username TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL,
                    linked_doctor_id TEXT NULL,
                    FOREIGN KEY (linked_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS patients (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    dob TEXT NOT NULL,
                    gender TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    address TEXT NOT NULL,
                    emergency_contact TEXT,
                    created_at TEXT NOT NULL
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS appointments (
                    appt_id TEXT PRIMARY KEY,
                    token_number INTEGER NOT NULL,
                    appointment_date TEXT NOT NULL,
                    time_slot TEXT NOT NULL,
                    patient_id TEXT NOT NULL,
                    doctor_id TEXT NOT NULL,
                    status TEXT NOT NULL,
                    notes TEXT,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE RESTRICT,
                    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT
                );
            """);

            // FR13: Enforce double-booking prevention at database level for active slots
            st.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS idx_active_doctor_slot
                ON appointments (doctor_id, appointment_date, time_slot)
                WHERE status IN ('SCHEDULED', 'COMPLETED');
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS consultations (
                    consultation_id TEXT PRIMARY KEY,
                    appt_id TEXT UNIQUE NOT NULL,
                    patient_id TEXT NOT NULL,
                    doctor_id TEXT NOT NULL,
                    symptoms TEXT NOT NULL,
                    diagnosis TEXT NOT NULL,
                    clinical_notes TEXT,
                    is_locked INTEGER NOT NULL DEFAULT 0,
                    finalized_at TEXT,
                    FOREIGN KEY (appt_id) REFERENCES appointments(appt_id) ON DELETE RESTRICT,
                    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE RESTRICT,
                    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS prescription_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    consultation_id TEXT NOT NULL,
                    medicine_name TEXT NOT NULL,
                    dosage TEXT NOT NULL,
                    frequency TEXT NOT NULL,
                    duration TEXT NOT NULL,
                    instructions TEXT,
                    FOREIGN KEY (consultation_id) REFERENCES consultations(consultation_id) ON DELETE CASCADE
                );
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS bills (
                    bill_id TEXT PRIMARY KEY,
                    appt_id TEXT UNIQUE NOT NULL,
                    patient_id TEXT NOT NULL,
                    doctor_id TEXT NOT NULL,
                    doctor_fee REAL NOT NULL,
                    clinic_charge REAL NOT NULL,
                    total_amount REAL NOT NULL,
                    status TEXT NOT NULL,
                    payment_method TEXT,
                    paid_amount REAL NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    paid_at TEXT,
                    FOREIGN KEY (appt_id) REFERENCES appointments(appt_id) ON DELETE RESTRICT,
                    FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE RESTRICT,
                    FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT
                );
            """);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize SQLite schema: " + e.getMessage(), e);
        }
    }
}
