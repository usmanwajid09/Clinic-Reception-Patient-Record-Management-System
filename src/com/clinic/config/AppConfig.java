package com.clinic.config;

import java.util.List;

/**
 * Central application configuration constants for database, fees, and clinic branding.
 */
public final class AppConfig {
    private AppConfig() {}

    public static final String CLINIC_NAME = "Shifa Clinic & Patient Healthcare Center";
    public static final String CLINIC_TAGLINE = "Quality Healthcare & Patient Record Management";
    public static final String CLINIC_ADDRESS = "Plot 42-B, Main Commercial Avenue, Phase 5 DHA, Lahore, Pakistan";
    public static final String CLINIC_CONTACT = "+92 (42) 3578-9012 | contact@shifaclinic.pk";
    public static final String CURRENCY_SYMBOL = "Rs. ";

    public static final String DEFAULT_DB_PATH = "data/clinic.db";
    public static final String DEFAULT_DB_URL = "jdbc:sqlite:" + DEFAULT_DB_PATH;

    public static final double CLINIC_SERVICE_CHARGE = 300.0;

    public static final List<String> DEPARTMENTS = List.of(
            "Cardiology",
            "Pediatrics",
            "General Medicine",
            "Orthopedics",
            "Dermatology"
    );

    public static final List<String> STANDARD_TIME_SLOTS = List.of(
            "09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM",
            "11:00 AM", "11:30 AM", "12:00 PM", "02:00 PM",
            "02:30 PM", "03:00 PM", "03:30 PM", "04:00 PM", "04:30 PM"
    );
}
