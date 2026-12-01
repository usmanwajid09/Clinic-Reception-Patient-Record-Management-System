package com.clinic.patterns;

import com.clinic.model.Bill;
import com.clinic.model.enums.PaymentMethod;
import com.clinic.validation.ValidationException;

/**
 * Factory Method + Strategy implementations for Cash, Card, and Online Transfer settlement.
 */
public final class PaymentStrategyFactory {
    private PaymentStrategyFactory() {}

    public static PaymentStrategy create(PaymentMethod method) {
        return switch (method) {
            case CASH -> new CashPaymentStrategy();
            case CARD -> new CardPaymentStrategy();
            case ONLINE_TRANSFER -> new OnlineTransferStrategy();
        };
    }

    private static final class CashPaymentStrategy implements PaymentStrategy {
        @Override public PaymentMethod method() { return PaymentMethod.CASH; }

        @Override
        public void validatePayment(Bill bill, double tenderedAmount) {
            if (tenderedAmount < bill.totalAmount()) {
                throw new ValidationException("Cash tendered cannot be less than total bill amount.");
            }
        }

        @Override
        public String settlementNote(double tenderedAmount, double totalAmount) {
            double change = Math.max(0.0, tenderedAmount - totalAmount);
            return String.format("Cash settled. Change due: Rs. %,.2f", change);
        }
    }

    private static final class CardPaymentStrategy implements PaymentStrategy {
        @Override public PaymentMethod method() { return PaymentMethod.CARD; }

        @Override
        public void validatePayment(Bill bill, double tenderedAmount) {
            if (Math.abs(tenderedAmount - bill.totalAmount()) > 0.01 && tenderedAmount < bill.totalAmount()) {
                throw new ValidationException("Card charge must cover the full invoice amount.");
            }
        }

        @Override
        public String settlementNote(double tenderedAmount, double totalAmount) {
            return String.format("POS Card authorization approved for Rs. %,.2f", totalAmount);
        }
    }

    private static final class OnlineTransferStrategy implements PaymentStrategy {
        @Override public PaymentMethod method() { return PaymentMethod.ONLINE_TRANSFER; }

        @Override
        public void validatePayment(Bill bill, double tenderedAmount) {
            if (tenderedAmount < bill.totalAmount()) {
                throw new ValidationException("Online transfer amount must cover the full invoice.");
            }
        }

        @Override
        public String settlementNote(double tenderedAmount, double totalAmount) {
            return String.format("IBFT / Online transfer verified for Rs. %,.2f", totalAmount);
        }
    }
}
