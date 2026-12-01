package com.clinic.repository;

import com.clinic.model.Patient;
import java.util.List;
import java.util.Optional;

public interface IPatientRepository {
    List<Patient> findAll();
    Optional<Patient> findById(String id);
    List<Patient> search(String query);
    Patient save(Patient patient);
    void update(Patient patient);
    String nextId();
}
