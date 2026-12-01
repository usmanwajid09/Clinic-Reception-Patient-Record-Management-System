package com.clinic.validation;

import com.clinic.model.Bill;
import com.clinic.model.enums.BillStatus;

/**
 * Validates Bill amounts and payment settlements (FR24-FR25).
 */
public final class BillingValidator implements IValidator<Bill> {
    @Override
    public void validate(Bill b) throws ValidationException {
        if (b == null) {
            throw new ValidationException("Bill cannot be null.");
        }
        if (b.doctorFee() < 0 || b.clinicCharge() < 0) {
            throw new ValidationException("Fee components cannot be negative.");
        }
        if (b.totalAmount() <= 0) {
            throw new ValidationException("Total bill amount must be greater than zero.");
        }
        if (b.status() == BillStatus.PAID) {
            if (b.paymentMethod() == null) {
                throw new ValidationException("Payment method is required for settled bills.");
            }
            if (b.paidAmount() < b.totalAmount()) {
                throw new ValidationException("Paid amount cannot be less than total bill amount.");
            }
        }
    }
}
