package com.clinic.validation;

import com.clinic.model.Patient;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Validates Patient demographic data (FR5).
 */
public final class PatientValidator implements IValidator<Patient> {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(03\\d{2}-?\\d{7}|\\+?\\d{10,13})$");

    @Override
    public void validate(Patient p) throws ValidationException {
        if (p == null) {
            throw new ValidationException("Patient record cannot be null.");
        }
        if (p.name().isBlank() || p.name().trim().length() < 2) {
            throw new ValidationException("Patient full name must be at least 2 characters.");
        }
        if (p.dob().isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth cannot be in the future.");
        }
        if (p.dob().isBefore(LocalDate.of(1900, 1, 1))) {
            throw new ValidationException("Please enter a valid date of birth (after 1900).");
        }
        if (p.gender().isBlank()) {
            throw new ValidationException("Please select a gender.");
        }
        if (!PHONE_PATTERN.matcher(p.phone().trim()).matches()) {
            throw new ValidationException("Contact number must be a valid phone format (e.g., 0300-1234567).");
        }
        if (p.address().isBlank()) {
            throw new ValidationException("Residential address is required.");
        }
    }
}
