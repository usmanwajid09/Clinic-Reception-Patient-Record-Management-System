package com.clinic.validation;

import com.clinic.model.Consultation;

/**
 * Validates Clinical Consultation & Prescription records (FR18-FR23).
 */
public final class ConsultationValidator implements IValidator<Consultation> {
    @Override
    public void validate(Consultation c) throws ValidationException {
        if (c == null) {
            throw new ValidationException("Consultation cannot be null.");
        }
        if (c.symptoms().isBlank()) {
            throw new ValidationException("Presenting symptoms must be recorded before finalizing.");
        }
        if (c.diagnosis().isBlank()) {
            throw new ValidationException("Primary diagnosis must be recorded before finalizing.");
        }
    }
}
