package com.clinic.service;

import com.clinic.model.Appointment;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.model.enums.AppointmentStatus;
import com.clinic.model.enums.DoctorAvailability;
import com.clinic.patterns.AppointmentQueueIterator;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.repository.IAppointmentRepository;
import com.clinic.repository.IDoctorRepository;
import com.clinic.repository.IPatientRepository;
import com.clinic.validation.IValidator;
import com.clinic.validation.ValidationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class AppointmentService {
    private final IAppointmentRepository apptRepo;
    private final IPatientRepository patientRepo;
    private final IDoctorRepository doctorRepo;
    private final IValidator<Appointment> validator;
    private final ClinicEventBus eventBus;

    public AppointmentService(IAppointmentRepository apptRepo, IPatientRepository patientRepo,
                              IDoctorRepository doctorRepo, IValidator<Appointment> validator,
                              ClinicEventBus eventBus) {
        this.apptRepo = apptRepo;
        this.patientRepo = patientRepo;
        this.doctorRepo = doctorRepo;
        this.validator = validator;
        this.eventBus = eventBus;
    }

    public List<Appointment> getAllAppointments() {
        return apptRepo.findAll();
    }

    public Optional<Appointment> findById(String apptId) {
        return apptRepo.findById(apptId);
    }

    public AppointmentQueueIterator getDoctorQueueIterator(String doctorId, LocalDate date, boolean scheduledOnly) {
        List<Appointment> queue = apptRepo.findByDoctorAndDate(doctorId, date);
        return new AppointmentQueueIterator(queue, scheduledOnly);
    }

    public boolean isSlotOccupied(String doctorId, LocalDate date, String timeSlot, String excludeApptId) {
        return apptRepo.existsActiveSlot(doctorId, date, timeSlot, excludeApptId);
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDate date, String timeSlot, String notes) {
        Patient patient = patientRepo.findById(patientId)
                .orElseThrow(() -> new ValidationException("Selected patient does not exist."));
        Doctor doctor = doctorRepo.findById(doctorId)
                .orElseThrow(() -> new ValidationException("Selected doctor does not exist."));

        if (doctor.availabilityStatus() == DoctorAvailability.ON_LEAVE) {
            throw new ValidationException(doctor.name() + " is currently On Leave and cannot accept bookings.");
        }

        // FR13: Double-booking prevention
        if (apptRepo.existsActiveSlot(doctorId, date, timeSlot, null)) {
            throw new ValidationException("Double-booking blocked: " + doctor.name() + " already has an active appointment on " + date + " at " + timeSlot + ".");
        }

        int token = apptRepo.nextTokenForDoctorDate(doctorId, date);
        Appointment appt = new Appointment(
                apptRepo.nextId(),
                token,
                date,
                timeSlot,
                patient.id(),
                patient.name(),
                doctor.id(),
                doctor.name(),
                doctor.department(),
                AppointmentStatus.SCHEDULED,
                notes
        );
        validator.validate(appt);
        Appointment saved = apptRepo.save(appt);
        eventBus.publish(ClinicEventBus.TOPIC_APPOINTMENTS);
        return saved;
    }

    public void rescheduleAppointment(String apptId, LocalDate newDate, String newTimeSlot) {
        Appointment existing = apptRepo.findById(apptId)
                .orElseThrow(() -> new ValidationException("Appointment not found: " + apptId));
        if (existing.status() == AppointmentStatus.COMPLETED) {
            throw new ValidationException("Completed appointments cannot be rescheduled.");
        }
        if (newDate.isBefore(LocalDate.now())) {
            throw new ValidationException("Rescheduled date cannot be in the past.");
        }
        if (apptRepo.existsActiveSlot(existing.doctorId(), newDate, newTimeSlot, apptId)) {
            throw new ValidationException("Double-booking blocked: " + existing.doctorName() + " is already booked on " + newDate + " at " + newTimeSlot + ".");
        }
        int token = existing.appointmentDate().equals(newDate)
                ? existing.tokenNumber()
                : apptRepo.nextTokenForDoctorDate(existing.doctorId(), newDate);
        apptRepo.updateSchedule(apptId, newDate, newTimeSlot, token);
        eventBus.publish(ClinicEventBus.TOPIC_APPOINTMENTS);
    }

    public void updateStatus(String apptId, AppointmentStatus newStatus) {
        Appointment existing = apptRepo.findById(apptId)
                .orElseThrow(() -> new ValidationException("Appointment not found: " + apptId));
        if (existing.status() == AppointmentStatus.COMPLETED && newStatus != AppointmentStatus.COMPLETED) {
            throw new ValidationException("Completed appointment status cannot be reverted.");
        }
        apptRepo.updateStatus(apptId, newStatus);
        eventBus.publish(ClinicEventBus.TOPIC_APPOINTMENTS);
    }
}
