package com.clinic.validation;

import com.clinic.config.AppConfig;
import com.clinic.model.Doctor;

/**
 * Validates Doctor registration and department association (FR6, FR7).
 */
public final class DoctorValidator implements IValidator<Doctor> {
    @Override
    public void validate(Doctor d) throws ValidationException {
        if (d == null) {
            throw new ValidationException("Doctor record cannot be null.");
        }
        if (d.name().isBlank() || d.name().trim().length() < 3) {
            throw new ValidationException("Doctor name must be at least 3 characters.");
        }
        if (!AppConfig.DEPARTMENTS.contains(d.department())) {
            throw new ValidationException("Department must be one of the recognized clinic departments.");
        }
        if (d.specialization().isBlank()) {
            throw new ValidationException("Specialization is required.");
        }
        if (d.qualification().isBlank()) {
            throw new ValidationException("Qualification is required.");
        }
        if (d.fee() < 0) {
            throw new ValidationException("Consultation fee cannot be negative.");
        }
    }
}
