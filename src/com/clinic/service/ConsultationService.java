package com.clinic.service;

import com.clinic.model.Appointment;
import com.clinic.model.Consultation;
import com.clinic.model.PrescriptionItem;
import com.clinic.model.VisitHistoryRecord;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.repository.IAppointmentRepository;
import com.clinic.repository.IConsultationRepository;
import com.clinic.validation.IValidator;
import com.clinic.validation.ValidationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class ConsultationService {
    private final IConsultationRepository consultationRepo;
    private final IAppointmentRepository appointmentRepo;
    private final IValidator<Consultation> validator;
    private final ClinicEventBus eventBus;

    public ConsultationService(IConsultationRepository consultationRepo,
                               IAppointmentRepository appointmentRepo,
                               IValidator<Consultation> validator,
                               ClinicEventBus eventBus) {
        this.consultationRepo = consultationRepo;
        this.appointmentRepo = appointmentRepo;
        this.validator = validator;
        this.eventBus = eventBus;
    }

    public Optional<Consultation> findByAppointmentId(String apptId) {
        return consultationRepo.findByAppointmentId(apptId);
    }

    public List<VisitHistoryRecord> getPatientVisitHistory(String patientId) {
        return consultationRepo.findPatientVisitHistory(patientId);
    }

    public Consultation saveOrFinalizeConsultation(String apptId, String actingDoctorId,
                                                   String symptoms, String diagnosis,
                                                   String notes, List<PrescriptionItem> rxItems,
                                                   boolean finalizeAndLock) {
        Appointment appt = appointmentRepo.findById(apptId)
                .orElseThrow(() -> new ValidationException("Appointment not found: " + apptId));

        if (!appt.doctorId().equals(actingDoctorId)) {
            throw new ValidationException("Access denied: Clinicians can only manage their own assigned appointments.");
        }

        Optional<Consultation> existingOpt = consultationRepo.findByAppointmentId(apptId);
        if (existingOpt.isPresent() && existingOpt.get().isLocked()) {
            throw new ValidationException("FR23 Immutability Guard: Finalized consultation records are permanently locked.");
        }

        String consId = existingOpt.map(Consultation::consultationId).orElseGet(consultationRepo::nextId);
        Consultation consultation = Consultation.builder()
                .consultationId(consId)
                .apptId(apptId)
                .patientId(appt.patientId())
                .doctorId(appt.doctorId())
                .symptoms(symptoms != null ? symptoms.trim() : "")
                .diagnosis(diagnosis != null ? diagnosis.trim() : "")
                .clinicalNotes(notes != null ? notes.trim() : "")
                .locked(finalizeAndLock)
                .finalizedAt(finalizeAndLock ? LocalDateTime.now() : null)
                .prescriptionItems(rxItems)
                .build();

        if (finalizeAndLock) {
            validator.validate(consultation);
        }

        consultationRepo.saveOrFinalize(consultation);
        eventBus.publish(ClinicEventBus.TOPIC_CONSULTATIONS);
        return consultation;
    }
}
