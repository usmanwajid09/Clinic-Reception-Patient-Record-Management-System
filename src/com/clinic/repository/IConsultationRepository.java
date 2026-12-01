package com.clinic.repository;

import com.clinic.model.Consultation;
import com.clinic.model.VisitHistoryRecord;
import java.util.List;
import java.util.Optional;

public interface IConsultationRepository {
    Optional<Consultation> findByAppointmentId(String apptId);
    List<VisitHistoryRecord> findPatientVisitHistory(String patientId);
    void saveOrFinalize(Consultation consultation);
    String nextId();
}
