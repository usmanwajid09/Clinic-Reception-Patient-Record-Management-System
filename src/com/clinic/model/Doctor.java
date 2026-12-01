package com.clinic.model;

import com.clinic.model.enums.DoctorAvailability;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Clinician domain entity with department, fee, schedule days, time slots, and duty status (FR6-FR10).
 */
public final class Doctor {
    private final String id;
    private final String name;
    private final String department;
    private final String specialization;
    private final String qualification;
    private final double fee;
    private final DoctorAvailability availabilityStatus;
    private final List<String> workingDays;
    private final List<String> timeSlots;

    public Doctor(String id, String name, String department, String specialization, String qualification,
                  double fee, DoctorAvailability availabilityStatus,
                  List<String> workingDays, List<String> timeSlots) {
        this.id = Objects.requireNonNull(id, "Doctor ID cannot be null");
        this.name = Objects.requireNonNull(name, "Doctor name cannot be null");
        this.department = Objects.requireNonNull(department, "Department cannot be null");
        this.specialization = Objects.requireNonNull(specialization, "Specialization cannot be null");
        this.qualification = Objects.requireNonNull(qualification, "Qualification cannot be null");
        this.fee = fee;
        this.availabilityStatus = Objects.requireNonNull(availabilityStatus, "Availability status cannot be null");
        this.workingDays = Collections.unmodifiableList(workingDays != null ? List.copyOf(workingDays) : List.of());
        this.timeSlots = Collections.unmodifiableList(timeSlots != null ? List.copyOf(timeSlots) : List.of());
    }

    public String id() { return id; }
    public String name() { return name; }
    public String department() { return department; }
    public String specialization() { return specialization; }
    public String qualification() { return qualification; }
    public double fee() { return fee; }
    public DoctorAvailability availabilityStatus() { return availabilityStatus; }
    public List<String> workingDays() { return workingDays; }
    public List<String> timeSlots() { return timeSlots; }

    public String workingDaysSummary() {
        return workingDays.isEmpty() ? "Not Configured" : String.join(", ", workingDays);
    }

    @Override
    public String toString() {
        return name + " — " + specialization;
    }
}
