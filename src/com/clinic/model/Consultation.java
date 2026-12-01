package com.clinic.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Clinical Consultation entity with Builder pattern and FR23 immutability lock flag.
 */
public final class Consultation {
    private final String consultationId;
    private final String apptId;
    private final String patientId;
    private final String doctorId;
    private final String symptoms;
    private final String diagnosis;
    private final String clinicalNotes;
    private final boolean locked;
    private final LocalDateTime finalizedAt;
    private final List<PrescriptionItem> prescriptionItems;

    private Consultation(Builder builder) {
        this.consultationId = Objects.requireNonNull(builder.consultationId, "Consultation ID cannot be null");
        this.apptId = Objects.requireNonNull(builder.apptId, "Appointment ID cannot be null");
        this.patientId = Objects.requireNonNull(builder.patientId, "Patient ID cannot be null");
        this.doctorId = Objects.requireNonNull(builder.doctorId, "Doctor ID cannot be null");
        this.symptoms = builder.symptoms != null ? builder.symptoms : "";
        this.diagnosis = builder.diagnosis != null ? builder.diagnosis : "";
        this.clinicalNotes = builder.clinicalNotes != null ? builder.clinicalNotes : "";
        this.locked = builder.locked;
        this.finalizedAt = builder.finalizedAt;
        this.prescriptionItems = Collections.unmodifiableList(new ArrayList<>(builder.prescriptionItems));
    }

    public String consultationId() { return consultationId; }
    public String apptId() { return apptId; }
    public String patientId() { return patientId; }
    public String doctorId() { return doctorId; }
    public String symptoms() { return symptoms; }
    public String diagnosis() { return diagnosis; }
    public String clinicalNotes() { return clinicalNotes; }
    public boolean isLocked() { return locked; }
    public LocalDateTime finalizedAt() { return finalizedAt; }
    public List<PrescriptionItem> prescriptionItems() { return prescriptionItems; }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String consultationId;
        private String apptId;
        private String patientId;
        private String doctorId;
        private String symptoms = "";
        private String diagnosis = "";
        private String clinicalNotes = "";
        private boolean locked = false;
        private LocalDateTime finalizedAt;
        private List<PrescriptionItem> prescriptionItems = new ArrayList<>();

        public Builder consultationId(String consultationId) { this.consultationId = consultationId; return this; }
        public Builder apptId(String apptId) { this.apptId = apptId; return this; }
        public Builder patientId(String patientId) { this.patientId = patientId; return this; }
        public Builder doctorId(String doctorId) { this.doctorId = doctorId; return this; }
        public Builder symptoms(String symptoms) { this.symptoms = symptoms; return this; }
        public Builder diagnosis(String diagnosis) { this.diagnosis = diagnosis; return this; }
        public Builder clinicalNotes(String clinicalNotes) { this.clinicalNotes = clinicalNotes; return this; }
        public Builder locked(boolean locked) { this.locked = locked; return this; }
        public Builder finalizedAt(LocalDateTime finalizedAt) { this.finalizedAt = finalizedAt; return this; }
        public Builder prescriptionItems(List<PrescriptionItem> items) {
            this.prescriptionItems = items != null ? new ArrayList<>(items) : new ArrayList<>();
            return this;
        }

        public Consultation build() {
            return new Consultation(this);
        }
    }
}
