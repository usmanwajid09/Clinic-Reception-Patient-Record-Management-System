package com.clinic.model;

import java.util.Objects;

/**
 * Single medicine line item within an electronic prescription (FR20-FR21).
 */
public record PrescriptionItem(
        String medicineName,
        String dosage,
        String frequency,
        String duration,
        String instructions
) {
    public PrescriptionItem {
        Objects.requireNonNull(medicineName, "Medicine name cannot be null");
        Objects.requireNonNull(dosage, "Dosage cannot be null");
        Objects.requireNonNull(frequency, "Frequency cannot be null");
        Objects.requireNonNull(duration, "Duration cannot be null");
        instructions = instructions != null ? instructions : "";
    }
}
