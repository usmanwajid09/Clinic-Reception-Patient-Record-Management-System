package com.clinic.patterns;

/**
 * Observer listener notified when clinic domain entities change.
 */
@FunctionalInterface
public interface ClinicDataListener {
    void onDataChanged(String topic);
}
