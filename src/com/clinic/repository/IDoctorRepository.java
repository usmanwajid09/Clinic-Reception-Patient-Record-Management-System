package com.clinic.repository;

import com.clinic.model.Doctor;
import com.clinic.model.enums.DoctorAvailability;
import java.util.List;
import java.util.Optional;

public interface IDoctorRepository {
    List<Doctor> findAll();
    Optional<Doctor> findById(String id);
    Doctor save(Doctor doctor);
    void updateSchedule(String doctorId, List<String> workingDays, List<String> timeSlots);
    void updateAvailability(String doctorId, DoctorAvailability status);
    String nextId();
}
