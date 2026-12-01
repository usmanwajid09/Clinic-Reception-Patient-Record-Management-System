package com.clinic.service;

import com.clinic.model.Appointment;
import com.clinic.model.Bill;
import com.clinic.model.Doctor;
import com.clinic.model.VisitHistoryRecord;
import com.clinic.model.enums.AppointmentStatus;
import com.clinic.model.enums.BillStatus;
import com.clinic.repository.IAppointmentRepository;
import com.clinic.repository.IBillRepository;
import com.clinic.repository.IConsultationRepository;
import com.clinic.repository.IDoctorRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Executive & Operational Analytics Service (FR27-FR30).
 */
public final class ReportService {
    public record DoctorPerformanceRow(String doctorId, String doctorName, String department, int totalBookings, int completed, int noShowOrCancelled) {}

    private final IAppointmentRepository apptRepo;
    private final IDoctorRepository doctorRepo;
    private final IConsultationRepository consultationRepo;
    private final IBillRepository billRepo;

    public ReportService(IAppointmentRepository apptRepo, IDoctorRepository doctorRepo,
                         IConsultationRepository consultationRepo, IBillRepository billRepo) {
        this.apptRepo = apptRepo;
        this.doctorRepo = doctorRepo;
        this.consultationRepo = consultationRepo;
        this.billRepo = billRepo;
    }

    public List<Appointment> getAppointmentReport(LocalDate start, LocalDate end) {
        return apptRepo.findByDateRange(start, end);
    }

    public List<DoctorPerformanceRow> getDoctorPerformanceReport(LocalDate start, LocalDate end) {
        List<Appointment> rangeAppts = apptRepo.findByDateRange(start, end);
        List<DoctorPerformanceRow> rows = new ArrayList<>();
        for (Doctor d : doctorRepo.findAll()) {
            List<Appointment> docAppts = rangeAppts.stream()
                    .filter(a -> a.doctorId().equals(d.id()))
                    .toList();
            int completed = (int) docAppts.stream().filter(a -> a.status() == AppointmentStatus.COMPLETED).count();
            int missed = (int) docAppts.stream().filter(a -> a.status() == AppointmentStatus.CANCELLED || a.status() == AppointmentStatus.NO_SHOW).count();
            rows.add(new DoctorPerformanceRow(d.id(), d.name(), d.department(), docAppts.size(), completed, missed));
        }
        return rows;
    }

    public List<VisitHistoryRecord> getPatientHistoryReport(String patientId) {
        return consultationRepo.findPatientVisitHistory(patientId);
    }

    public List<Bill> getRevenueReport(LocalDate start, LocalDate end) {
        return billRepo.findByDateRange(start, end);
    }

    public double computeCollectedRevenue(List<Bill> bills) {
        return bills.stream()
                .filter(b -> b.status() == BillStatus.PAID)
                .mapToDouble(Bill::totalAmount)
                .sum();
    }
}
