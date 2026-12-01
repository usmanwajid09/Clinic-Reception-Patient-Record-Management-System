package com.clinic.repository.sqlite;

import com.clinic.db.DatabaseManager;
import com.clinic.repository.*;

/**
 * Concrete Factory Method implementation producing SQLite-backed repositories.
 */
public final class SqliteRepositoryFactory implements RepositoryFactory {
    private final DatabaseManager db;

    public SqliteRepositoryFactory(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public IUserRepository createUserRepository() {
        return new SqliteUserRepository(db);
    }

    @Override
    public IPatientRepository createPatientRepository() {
        return new SqlitePatientRepository(db);
    }

    @Override
    public IDoctorRepository createDoctorRepository() {
        return new SqliteDoctorRepository(db);
    }

    @Override
    public IAppointmentRepository createAppointmentRepository() {
        return new SqliteAppointmentRepository(db);
    }

    @Override
    public IConsultationRepository createConsultationRepository() {
        return new SqliteConsultationRepository(db);
    }

    @Override
    public IBillRepository createBillRepository() {
        return new SqliteBillRepository(db);
    }
}
