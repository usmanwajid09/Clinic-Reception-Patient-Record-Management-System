package com.clinic.model.enums;

public enum PaymentMethod {
    CASH("Cash"),
    CARD("Card"),
    ONLINE_TRANSFER("Online Transfer");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}
