package com.cjlu.hotel.service;

import com.cjlu.hotel.dao.SettingsDao;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.LongStayPricing;
import com.cjlu.hotel.model.PricingStrategy;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.SeasonalSurchargePricing;
import com.cjlu.hotel.model.StandardPricing;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Chooses which {@link PricingStrategy} applies to a new reservation.
 *
 * <p>The service is the only place that knows the composition rule: start from the rack
 * rate, add the manager's seasonal surcharge when one is set, and finally apply the
 * long-stay discount. Both variations are decorators, so neither has to know about the
 * other and the order in which they are applied is a one-line decision here.</p>
 *
 * <p>The surcharge the manager sets is written to the {@code settings} table, so it is
 * still in force after the application is restarted. In Project 1 it lived in a field and
 * was silently forgotten at every shutdown.</p>
 */
public class PricingService {

    /** Name of the setting that stores the seasonal surcharge. */
    public static final String SEASONAL_SURCHARGE_SETTING = "seasonal_surcharge_percent";

    private final SettingsDao settings;

    private double seasonalSurchargePercent;

    public PricingService(SettingsDao settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.seasonalSurchargePercent = settings.find(SEASONAL_SURCHARGE_SETTING)
                .map(PricingService::parsePercent)
                .orElse(0.0);
    }

    private static double parsePercent(String stored) {
        try {
            return Double.parseDouble(stored.trim());
        } catch (NumberFormatException | NullPointerException notANumber) {
            return 0.0;
        }
    }

    /**
     * @return the pricing policy that should be quoted right now.
     */
    public PricingStrategy currentStrategy() {
        PricingStrategy strategy = new StandardPricing();
        if (seasonalSurchargePercent > 0) {
            strategy = new SeasonalSurchargePricing(strategy, seasonalSurchargePercent);
        }
        return new LongStayPricing(strategy);
    }

    /**
     * @return the name of the current policy, stored on each new booking for audit.
     */
    public String describeCurrentPolicy() {
        return currentStrategy().name();
    }

    /**
     * Works out the price of a stay.
     *
     * @param room     the room to be booked
     * @param checkIn  first night
     * @param checkOut departure morning
     * @throws ValidationException when the date range is not a valid stay
     */
    public double quote(Room room, LocalDate checkIn, LocalDate checkOut) throws ValidationException {
        try {
            return currentStrategy().calculate(room, checkIn, checkOut);
        } catch (IllegalArgumentException invalid) {
            throw new ValidationException(invalid.getMessage(), invalid);
        }
    }

    public double getSeasonalSurchargePercent() {
        return seasonalSurchargePercent;
    }

    /**
     * Sets the hotel-wide seasonal surcharge and stores it, so that it survives a restart.
     *
     * @param percent a percentage between 0 and
     *                {@link SeasonalSurchargePricing#MAX_SURCHARGE_PERCENT}
     * @throws ValidationException when the value is outside the accepted range
     */
    public void setSeasonalSurcharge(double percent) throws ValidationException {
        if (percent < 0 || percent > SeasonalSurchargePricing.MAX_SURCHARGE_PERCENT) {
            throw new ValidationException(String.format(
                    "The seasonal surcharge must be between 0 and %.0f%%.",
                    SeasonalSurchargePricing.MAX_SURCHARGE_PERCENT));
        }
        this.seasonalSurchargePercent = percent;
        settings.put(SEASONAL_SURCHARGE_SETTING, String.valueOf(percent));
    }
}
