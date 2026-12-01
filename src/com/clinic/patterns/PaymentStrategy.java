package com.clinic.patterns;

import com.clinic.model.Bill;
import com.clinic.model.enums.PaymentMethod;
import com.clinic.validation.ValidationException;

/**
 * GoF Strategy Pattern: Method-specific payment validation and settlement formatting.
 */
public interface PaymentStrategy {
    PaymentMethod method();
    void validatePayment(Bill bill, double tenderedAmount) throws ValidationException;
    String settlementNote(double tenderedAmount, double totalAmount);
}
