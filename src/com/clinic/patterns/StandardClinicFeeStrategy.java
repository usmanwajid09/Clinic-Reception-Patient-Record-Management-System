package com.clinic.patterns;

/**
 * Standard outpatient clinic fee calculation (Doctor Consultation Fee + Clinic Service Charge).
 */
public final class StandardClinicFeeStrategy implements FeeCalculationStrategy {
    @Override
    public double calculateTotal(double doctorFee, double clinicServiceCharge) {
        return Math.max(0.0, doctorFee) + Math.max(0.0, clinicServiceCharge);
    }
}
