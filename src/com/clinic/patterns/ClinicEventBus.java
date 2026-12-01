package com.clinic.patterns;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe Singleton Observer Event Bus keeping Swing panels synchronized across workflows.
 */
public final class ClinicEventBus {
    public static final String TOPIC_PATIENTS = "PATIENTS";
    public static final String TOPIC_DOCTORS = "DOCTORS";
    public static final String TOPIC_APPOINTMENTS = "APPOINTMENTS";
    public static final String TOPIC_CONSULTATIONS = "CONSULTATIONS";
    public static final String TOPIC_BILLS = "BILLS";

    private static final ClinicEventBus INSTANCE = new ClinicEventBus();
    private final List<ClinicDataListener> listeners = new CopyOnWriteArrayList<>();

    private ClinicEventBus() {}

    public static ClinicEventBus getInstance() {
        return INSTANCE;
    }

    public void subscribe(ClinicDataListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void unsubscribe(ClinicDataListener listener) {
        listeners.remove(listener);
    }

    public void publish(String topic) {
        for (ClinicDataListener listener : listeners) {
            listener.onDataChanged(topic);
        }
    }
}
