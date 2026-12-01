package com.clinic.model;

import com.clinic.model.enums.AppointmentStatus;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Scheduled outpatient appointment entity with token number and lifecycle status (FR11-FR16).
 */
public record Appointment(
        String apptId,
        int tokenNumber,
        LocalDate appointmentDate,
        String timeSlot,
        String patientId,
        String patientName,
        String doctorId,
        String doctorName,
        String department,
        AppointmentStatus status,
        String notes
) {
    public Appointment {
        Objects.requireNonNull(apptId, "Appointment ID cannot be null");
        Objects.requireNonNull(appointmentDate, "Appointment date cannot be null");
        Objects.requireNonNull(timeSlot, "Time slot cannot be null");
        Objects.requireNonNull(patientId, "Patient ID cannot be null");
        Objects.requireNonNull(doctorId, "Doctor ID cannot be null");
        Objects.requireNonNull(status, "Status cannot be null");
        notes = notes != null ? notes : "";
    }

    @Override
    public String toString() {
        return String.format("Token #%02d — %s (%s) [%s]", tokenNumber, patientName, timeSlot, status.name());
    }
}
