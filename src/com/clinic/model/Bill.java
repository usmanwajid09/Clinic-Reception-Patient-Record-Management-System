package com.clinic.model;

import com.clinic.model.enums.BillStatus;
import com.clinic.model.enums.PaymentMethod;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Clinic Bill entity with Builder pattern (FR24-FR26).
 */
public final class Bill {
    private final String billId;
    private final String apptId;
    private final String patientId;
    private final String patientName;
    private final String doctorId;
    private final String doctorName;
    private final double doctorFee;
    private final double clinicCharge;
    private final double totalAmount;
    private final BillStatus status;
    private final PaymentMethod paymentMethod;
    private final double paidAmount;
    private final LocalDateTime createdAt;
    private final LocalDateTime paidAt;

    private Bill(Builder builder) {
        this.billId = Objects.requireNonNull(builder.billId, "Bill ID cannot be null");
        this.apptId = Objects.requireNonNull(builder.apptId, "Appointment ID cannot be null");
        this.patientId = Objects.requireNonNull(builder.patientId, "Patient ID cannot be null");
        this.patientName = builder.patientName != null ? builder.patientName : "";
        this.doctorId = Objects.requireNonNull(builder.doctorId, "Doctor ID cannot be null");
        this.doctorName = builder.doctorName != null ? builder.doctorName : "";
        this.doctorFee = builder.doctorFee;
        this.clinicCharge = builder.clinicCharge;
        this.totalAmount = builder.totalAmount;
        this.status = Objects.requireNonNull(builder.status, "Bill status cannot be null");
        this.paymentMethod = builder.paymentMethod;
        this.paidAmount = builder.paidAmount;
        this.createdAt = Objects.requireNonNull(builder.createdAt, "Created timestamp cannot be null");
        this.paidAt = builder.paidAt;
    }

    public String billId() { return billId; }
    public String apptId() { return apptId; }
    public String patientId() { return patientId; }
    public String patientName() { return patientName; }
    public String doctorId() { return doctorId; }
    public String doctorName() { return doctorName; }
    public double doctorFee() { return doctorFee; }
    public double clinicCharge() { return clinicCharge; }
    public double totalAmount() { return totalAmount; }
    public BillStatus status() { return status; }
    public PaymentMethod paymentMethod() { return paymentMethod; }
    public double paidAmount() { return paidAmount; }
    public LocalDateTime createdAt() { return createdAt; }
    public LocalDateTime paidAt() { return paidAt; }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String billId;
        private String apptId;
        private String patientId;
        private String patientName = "";
        private String doctorId;
        private String doctorName = "";
        private double doctorFee;
        private double clinicCharge;
        private double totalAmount;
        private BillStatus status = BillStatus.UNPAID;
        private PaymentMethod paymentMethod;
        private double paidAmount = 0.0;
        private LocalDateTime createdAt = LocalDateTime.now();
        private LocalDateTime paidAt;

        public Builder billId(String billId) { this.billId = billId; return this; }
        public Builder apptId(String apptId) { this.apptId = apptId; return this; }
        public Builder patientId(String patientId) { this.patientId = patientId; return this; }
        public Builder patientName(String patientName) { this.patientName = patientName; return this; }
        public Builder doctorId(String doctorId) { this.doctorId = doctorId; return this; }
        public Builder doctorName(String doctorName) { this.doctorName = doctorName; return this; }
        public Builder doctorFee(double doctorFee) { this.doctorFee = doctorFee; return this; }
        public Builder clinicCharge(double clinicCharge) { this.clinicCharge = clinicCharge; return this; }
        public Builder totalAmount(double totalAmount) { this.totalAmount = totalAmount; return this; }
        public Builder status(BillStatus status) { this.status = status; return this; }
        public Builder paymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; return this; }
        public Builder paidAmount(double paidAmount) { this.paidAmount = paidAmount; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder paidAt(LocalDateTime paidAt) { this.paidAt = paidAt; return this; }

        public Bill build() {
            return new Bill(this);
        }
    }
}
