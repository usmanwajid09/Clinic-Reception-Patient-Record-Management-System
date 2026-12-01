package com.clinic.service;

import com.clinic.config.AppConfig;
import com.clinic.model.Doctor;
import com.clinic.model.enums.DoctorAvailability;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.repository.IDoctorRepository;
import com.clinic.validation.IValidator;

import java.util.List;
import java.util.Optional;

public final class DoctorService {
    private final IDoctorRepository repo;
    private final IValidator<Doctor> validator;
    private final ClinicEventBus eventBus;

    public DoctorService(IDoctorRepository repo, IValidator<Doctor> validator, ClinicEventBus eventBus) {
        this.repo = repo;
        this.validator = validator;
        this.eventBus = eventBus;
    }

    public List<Doctor> getAllDoctors() {
        return repo.findAll();
    }

    public Optional<Doctor> findById(String id) {
        return repo.findById(id);
    }

    public List<Doctor> filterDoctors(String department, String specialization) {
        return repo.findAll().stream()
                .filter(d -> department == null || "All Departments".equals(department) || d.department().equalsIgnoreCase(department))
                .filter(d -> specialization == null || "All Specializations".equals(specialization) || d.specialization().equalsIgnoreCase(specialization))
                .toList();
    }

    public Doctor registerDoctor(String name, String department, String specialization, String qualification, double fee) {
        Doctor doc = new Doctor(
                repo.nextId(),
                name.trim(),
                department,
                specialization.trim(),
                qualification.trim(),
                fee,
                DoctorAvailability.AVAILABLE,
                List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"),
                AppConfig.STANDARD_TIME_SLOTS.subList(0, 5)
        );
        validator.validate(doc);
        Doctor saved = repo.save(doc);
        eventBus.publish(ClinicEventBus.TOPIC_DOCTORS);
        return saved;
    }

    public void updateSchedule(String doctorId, List<String> workingDays, List<String> timeSlots) {
        repo.updateSchedule(doctorId, workingDays, timeSlots);
        eventBus.publish(ClinicEventBus.TOPIC_DOCTORS);
    }

    public void updateAvailability(String doctorId, DoctorAvailability status) {
        repo.updateAvailability(doctorId, status);
        eventBus.publish(ClinicEventBus.TOPIC_DOCTORS);
    }
}
