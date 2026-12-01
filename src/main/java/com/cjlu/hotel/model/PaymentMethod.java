package com.cjlu.hotel.model;

/**
 * How a guest settled a payment. The physical payment gateway is out of scope for
 * Project 1, so the front desk simply records which method was used.
 */
public enum PaymentMethod {

    CASH("Cash"),
    CARD("Credit / debit card"),
    BANK_TRANSFER("Bank transfer");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
