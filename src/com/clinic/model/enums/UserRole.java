package com.clinic.model.enums;

public enum UserRole {
    RECEPTIONIST("Receptionist", "Front Desk, Patient Intake, Appointments & Cashier"),
    DOCTOR("Doctor", "Clinical Workstation, Patient Queue & Electronic Prescriptions"),
    ADMINISTRATOR("Administrator", "Clinician Directory, Work Schedules & Executive Reports");

    private final String displayName;
    private final String description;

    UserRole(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
}
