package com.clinic.repository;

import com.clinic.model.Bill;
import com.clinic.model.enums.PaymentMethod;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IBillRepository {
    List<Bill> findAll();
    Optional<Bill> findById(String billId);
    Optional<Bill> findByAppointmentId(String apptId);
    List<Bill> findByDateRange(LocalDate start, LocalDate end);
    Bill save(Bill bill);
    void markPaid(String billId, PaymentMethod method, double paidAmount, LocalDateTime paidAt);
    String nextId();
}
