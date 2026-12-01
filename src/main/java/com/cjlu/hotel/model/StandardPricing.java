package com.cjlu.hotel.model;

import com.cjlu.hotel.util.Money;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Base rate only: every night is charged at the published rack rate of the room.
 */
public class StandardPricing implements PricingStrategy {

    /**
     * Counts the nights of a stay.
     *
     * @throws IllegalArgumentException when the stay is empty or reversed
     */
    protected static int nightsBetween(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("check-in and check-out dates are required");
        }
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            throw new IllegalArgumentException("check-out must be after check-in");
        }
        return (int) nights;
    }

    @Override
    public String name() {
        return "Standard rack rate";
    }

    @Override
    public double calculate(Room room, LocalDate checkIn, LocalDate checkOut) {
        int nights = nightsBetween(checkIn, checkOut);
        return Money.round(nights * room.nightlyRate());
    }
}
