package com.clinic.service;

import com.clinic.config.AppConfig;
import com.clinic.model.Appointment;
import com.clinic.model.Bill;
import com.clinic.model.Doctor;
import com.clinic.model.enums.BillStatus;
import com.clinic.model.enums.PaymentMethod;
import com.clinic.patterns.ClinicEventBus;
import com.clinic.patterns.FeeCalculationStrategy;
import com.clinic.patterns.PaymentStrategy;
import com.clinic.patterns.PaymentStrategyFactory;
import com.clinic.patterns.ReceiptPrinterAdapter;
import com.clinic.repository.IAppointmentRepository;
import com.clinic.repository.IBillRepository;
import com.clinic.repository.IDoctorRepository;
import com.clinic.validation.IValidator;
import com.clinic.validation.ValidationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class BillingService {
    private final IBillRepository billRepo;
    private final IAppointmentRepository apptRepo;
    private final IDoctorRepository doctorRepo;
    private final IValidator<Bill> validator;
    private final FeeCalculationStrategy feeStrategy;
    private final ClinicEventBus eventBus;

    public BillingService(IBillRepository billRepo, IAppointmentRepository apptRepo,
                          IDoctorRepository doctorRepo, IValidator<Bill> validator,
                          FeeCalculationStrategy feeStrategy, ClinicEventBus eventBus) {
        this.billRepo = billRepo;
        this.apptRepo = apptRepo;
        this.doctorRepo = doctorRepo;
        this.validator = validator;
        this.feeStrategy = feeStrategy;
        this.eventBus = eventBus;
    }

    public List<Bill> getAllBills() {
        return billRepo.findAll();
    }

    public Optional<Bill> findById(String billId) {
        return billRepo.findById(billId);
    }

    public Bill ensureBillForAppointment(String apptId) {
        Optional<Bill> existing = billRepo.findByAppointmentId(apptId);
        if (existing.isPresent()) {
            return existing.get();
        }
        Appointment appt = apptRepo.findById(apptId)
                .orElseThrow(() -> new ValidationException("Appointment not found for billing: " + apptId));
        Doctor doctor = doctorRepo.findById(appt.doctorId())
                .orElseThrow(() -> new ValidationException("Doctor not found for billing: " + appt.doctorId()));

        double doctorFee = doctor.fee();
        double clinicCharge = AppConfig.CLINIC_SERVICE_CHARGE;
        double total = feeStrategy.calculateTotal(doctorFee, clinicCharge);

        Bill bill = Bill.builder()
                .billId(billRepo.nextId())
                .apptId(appt.apptId())
                .patientId(appt.patientId())
                .patientName(appt.patientName())
                .doctorId(appt.doctorId())
                .doctorName(appt.doctorName())
                .doctorFee(doctorFee)
                .clinicCharge(clinicCharge)
                .totalAmount(total)
                .status(BillStatus.UNPAID)
                .createdAt(LocalDateTime.now())
                .build();

        validator.validate(bill);
        Bill saved = billRepo.save(bill);
        eventBus.publish(ClinicEventBus.TOPIC_BILLS);
        return saved;
    }

    public String recordPayment(String billId, PaymentMethod method, double tenderedAmount) {
        Bill bill = billRepo.findById(billId)
                .orElseThrow(() -> new ValidationException("Bill not found: " + billId));
        if (bill.status() == BillStatus.PAID) {
            throw new ValidationException("Bill " + billId + " is already marked PAID.");
        }
        PaymentStrategy strategy = PaymentStrategyFactory.create(method);
        strategy.validatePayment(bill, tenderedAmount);

        billRepo.markPaid(billId, method, bill.totalAmount(), LocalDateTime.now());
        eventBus.publish(ClinicEventBus.TOPIC_BILLS);
        return strategy.settlementNote(tenderedAmount, bill.totalAmount());
    }

    public ReceiptPrinterAdapter createReceiptAdapter(String billId) {
        Bill bill = billRepo.findById(billId)
                .orElseThrow(() -> new ValidationException("Bill not found: " + billId));
        return new ReceiptPrinterAdapter(bill);
    }
}
