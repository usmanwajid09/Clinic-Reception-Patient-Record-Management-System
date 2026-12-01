package com.clinic.patterns;

/**
 * GoF Strategy Pattern: Calculates total outpatient bill from clinician fee.
 */
@FunctionalInterface
public interface FeeCalculationStrategy {
    double calculateTotal(double doctorFee, double clinicServiceCharge);
}
