package com.clinic.service;

import com.clinic.model.Bill;
import com.clinic.model.Consultation;
import com.clinic.model.PrescriptionItem;
import com.clinic.model.enums.AppointmentStatus;

import java.util.List;

/**
 * GoF Facade Pattern: Coordinates multi-service clinical workflow in one unified call:
 * 1) Finalizes & locks consultation + prescriptions (FR22, FR23)
 * 2) Marks the appointment COMPLETED (FR15)
 * 3) Auto-generates an UNPAID bill with Doctor Fee + Clinic Charge (FR24)
 */
public final class ClinicWorkflowFacade {
    private final ConsultationService consultationService;
    private final AppointmentService appointmentService;
    private final BillingService billingService;

    public record FinalizationResult(Consultation consultation, Bill generatedBill) {}

    public ClinicWorkflowFacade(ConsultationService consultationService,
                                AppointmentService appointmentService,
                                BillingService billingService) {
        this.consultationService = consultationService;
        this.appointmentService = appointmentService;
        this.billingService = billingService;
    }

    public FinalizationResult finalizeConsultationAndGenerateBill(String apptId, String actingDoctorId,
                                                                    String symptoms, String diagnosis,
                                                                    String notes, List<PrescriptionItem> rxItems) {
        Consultation consultation = consultationService.saveOrFinalizeConsultation(
                apptId, actingDoctorId, symptoms, diagnosis, notes, rxItems, true
        );
        appointmentService.updateStatus(apptId, AppointmentStatus.COMPLETED);
        Bill bill = billingService.ensureBillForAppointment(apptId);
        return new FinalizationResult(consultation, bill);
    }
}
