package com.clinic.service;

import com.clinic.model.Patient;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.repository.IPatientRepository;
import com.clinic.validation.IValidator;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class PatientService {
    private final IPatientRepository repo;
    private final IValidator<Patient> validator;
    private final ClinicEventBus eventBus;

    public PatientService(IPatientRepository repo, IValidator<Patient> validator, ClinicEventBus eventBus) {
        this.repo = repo;
        this.validator = validator;
        this.eventBus = eventBus;
    }

    public List<Patient> getAllPatients() {
        return repo.findAll();
    }

    public List<Patient> searchPatients(String query) {
        return repo.search(query);
    }

    public Optional<Patient> findById(String id) {
        return repo.findById(id);
    }

    public Patient registerPatient(String name, LocalDate dob, String gender, String phone, String address, String emergencyContact) {
        Patient patient = new Patient(repo.nextId(), name.trim(), dob, gender, phone.trim(), address.trim(), emergencyContact.trim());
        validator.validate(patient);
        Patient saved = repo.save(patient);
        eventBus.publish(ClinicEventBus.TOPIC_PATIENTS);
        return saved;
    }

    public Patient updatePatient(String id, String name, LocalDate dob, String gender, String phone, String address, String emergencyContact) {
        Patient updated = new Patient(id, name.trim(), dob, gender, phone.trim(), address.trim(), emergencyContact.trim());
        validator.validate(updated);
        repo.update(updated);
        eventBus.publish(ClinicEventBus.TOPIC_PATIENTS);
        return updated;
    }
}
