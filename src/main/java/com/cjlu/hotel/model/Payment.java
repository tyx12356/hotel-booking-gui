package com.cjlu.hotel.model;

import com.cjlu.hotel.util.Money;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One received payment against a booking.
 *
 * <p>Iteration 1 kept a single {@code paid} counter on the booking, so it was impossible
 * to answer "when was this settled, how, and by whom". Modelling each payment as its own
 * record gives an auditable trail and is the reason {@code Booking} aggregates a list of
 * {@code Payment} objects (composition).</p>
 */
public class Payment implements Identifiable {

    private final String paymentId;
    private final String bookingId;
    private final double amount;
    private final PaymentMethod method;
    private final LocalDateTime paidAt;

    public Payment(String paymentId, String bookingId, double amount,
                   PaymentMethod method, LocalDateTime paidAt) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("payment id must not be blank");
        }
        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException("payment must belong to a booking");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("payment amount must be greater than zero");
        }
        this.paymentId = paymentId.trim();
        this.bookingId = bookingId.trim();
        this.amount = Money.round(amount);
        this.method = Objects.requireNonNull(method, "method");
        this.paidAt = Objects.requireNonNull(paidAt, "paidAt");
    }

    @Override
    public String getId() {
        return paymentId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public double getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    @Override
    public String toString() {
        return String.format("%s | booking %s | %s | %s | %s",
                paymentId, bookingId, Money.format(amount), method, paidAt);
    }
}
