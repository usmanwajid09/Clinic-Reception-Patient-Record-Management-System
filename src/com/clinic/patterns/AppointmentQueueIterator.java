package com.clinic.patterns;

import com.clinic.model.Appointment;
import com.clinic.model.enums.AppointmentStatus;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * GoF Iterator Pattern: Traverses a doctor's patient queue in ascending token order,
 * optionally filtering to only active SCHEDULED appointments.
 */
public final class AppointmentQueueIterator implements Iterator<Appointment>, Iterable<Appointment> {
    private final List<Appointment> orderedQueue;
    private int cursor = 0;

    public AppointmentQueueIterator(List<Appointment> appointments, boolean scheduledOnly) {
        this.orderedQueue = appointments.stream()
                .filter(a -> !scheduledOnly || a.status() == AppointmentStatus.SCHEDULED)
                .sorted(Comparator.comparingInt(Appointment::tokenNumber))
                .toList();
    }

    @Override
    public boolean hasNext() {
        return cursor < orderedQueue.size();
    }

    @Override
    public Appointment next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more appointments in queue.");
        }
        return orderedQueue.get(cursor++);
    }

    @Override
    public Iterator<Appointment> iterator() {
        return this;
    }

    public int totalCount() {
        return orderedQueue.size();
    }
}
