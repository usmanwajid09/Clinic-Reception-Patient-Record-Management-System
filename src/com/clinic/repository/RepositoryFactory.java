package com.clinic.repository;

/**
 * Factory Method interface for creating data repository instances (GoF Factory Method).
 */
public interface RepositoryFactory {
    IUserRepository createUserRepository();
    IPatientRepository createPatientRepository();
    IDoctorRepository createDoctorRepository();
    IAppointmentRepository createAppointmentRepository();
    IConsultationRepository createConsultationRepository();
    IBillRepository createBillRepository();
}
