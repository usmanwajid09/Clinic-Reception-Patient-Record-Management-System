package com.clinic.model.enums;

public enum DoctorAvailability {
    AVAILABLE("Available"),
    ON_LEAVE("On Leave"),
    EMERGENCY_ONLY("Emergency Only");

    private final String label;

    DoctorAvailability(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
