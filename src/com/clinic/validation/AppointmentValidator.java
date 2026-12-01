package com.clinic.validation;

import com.clinic.model.Appointment;
import java.time.LocalDate;

/**
 * Validates Appointment booking attributes (FR11-FR13).
 */
public final class AppointmentValidator implements IValidator<Appointment> {
    @Override
    public void validate(Appointment a) throws ValidationException {
        if (a == null) {
            throw new ValidationException("Appointment cannot be null.");
        }
        if (a.patientId().isBlank()) {
            throw new ValidationException("A valid patient must be selected.");
        }
        if (a.doctorId().isBlank()) {
            throw new ValidationException("A valid doctor must be selected.");
        }
        if (a.appointmentDate().isBefore(LocalDate.now())) {
            throw new ValidationException("Appointment date cannot be in the past.");
        }
        if (a.timeSlot().isBlank()) {
            throw new ValidationException("Please select a consultation time slot.");
        }
    }
}
