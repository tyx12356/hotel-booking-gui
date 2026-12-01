package com.cjlu.hotel.model;

import com.cjlu.hotel.util.Money;

import java.time.LocalDate;

/**
 * Grants a percentage discount to stays of at least
 * {@value #THRESHOLD_NIGHTS} nights.
 *
 * <p>This is the <em>strategy</em> half of the pricing pair: the decision is made by the
 * caller (see {@code PricingService}) from the length of the stay, and the decorated
 * result is simply discounted here.</p>
 */
public class LongStayPricing extends AbstractPricingDecorator {

    /** Minimum number of nights that qualifies for the discount. */
    public static final int THRESHOLD_NIGHTS = 7;

    /** Fraction taken off the base price. */
    public static final double DISCOUNT = 0.10;

    public LongStayPricing(PricingStrategy wrapped) {
        super(wrapped);
    }

    @Override
    public String name() {
        return wrapped().name() + " less 10% long-stay discount ("
                + THRESHOLD_NIGHTS + "+ nights)";
    }

    @Override
    public double calculate(Room room, LocalDate checkIn, LocalDate checkOut) {
        double base = wrapped().calculate(room, checkIn, checkOut);
        int nights = StandardPricing.nightsBetween(checkIn, checkOut);
        if (nights < THRESHOLD_NIGHTS) {
            return base;
        }
        return Money.round(base * (1.0 - DISCOUNT));
    }
}
