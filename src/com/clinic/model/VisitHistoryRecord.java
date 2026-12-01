package com.clinic.model;

/**
 * Read-only projection for patient medical visit history (FR4 & FR29).
 */
public record VisitHistoryRecord(
        String dateTime,
        String doctorName,
        String department,
        String symptoms,
        String diagnosis,
        String rxSummary
) {}
