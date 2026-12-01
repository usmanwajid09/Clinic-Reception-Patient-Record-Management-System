package com.clinic.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Patient domain entity (FR1-FR5).
 */
public record Patient(
        String id,
        String name,
        LocalDate dob,
        String gender,
        String phone,
        String address,
        String emergencyContact
) {
    public Patient {
        Objects.requireNonNull(id, "Patient ID cannot be null");
        Objects.requireNonNull(name, "Patient name cannot be null");
        Objects.requireNonNull(dob, "Date of birth cannot be null");
        Objects.requireNonNull(gender, "Gender cannot be null");
        Objects.requireNonNull(phone, "Phone cannot be null");
        Objects.requireNonNull(address, "Address cannot be null");
        emergencyContact = emergencyContact != null ? emergencyContact : "";
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
