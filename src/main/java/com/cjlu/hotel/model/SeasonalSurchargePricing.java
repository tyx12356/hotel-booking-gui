package com.cjlu.hotel.model;

import com.cjlu.hotel.util.Money;

import java.time.LocalDate;

/**
 * Applies the seasonal surcharge set by the manager on top of another strategy.
 *
 * <p>The surcharge is a hotel wide percentage rather than a per-room price edit, which is
 * what the front desk actually needs during a peak period: one value changes every
 * quotation, and it can be set back to zero afterwards without touching the rooms.</p>
 */
public class SeasonalSurchargePricing extends AbstractPricingDecorator {

    /** Largest surcharge the manager may configure, in percent. */
    public static final double MAX_SURCHARGE_PERCENT = 100.0;

    private final double surchargePercent;

    /**
     * @param wrapped          the strategy to surcharge
     * @param surchargePercent percentage added, between 0 and
     *                         {@value #MAX_SURCHARGE_PERCENT}
     */
    public SeasonalSurchargePricing(PricingStrategy wrapped, double surchargePercent) {
        super(wrapped);
        if (surchargePercent < 0 || surchargePercent > MAX_SURCHARGE_PERCENT) {
            throw new IllegalArgumentException(
                    "seasonal surcharge must be between 0 and " + (int) MAX_SURCHARGE_PERCENT + "%");
        }
        this.surchargePercent = surchargePercent;
    }

    public double getSurchargePercent() {
        return surchargePercent;
    }

    @Override
    public String name() {
        return String.format("%s plus %.0f%% seasonal surcharge", wrapped().name(), surchargePercent);
    }

    @Override
    public double calculate(Room room, LocalDate checkIn, LocalDate checkOut) {
        double base = wrapped().calculate(room, checkIn, checkOut);
        return Money.round(base * (1.0 + surchargePercent / 100.0));
    }
}
