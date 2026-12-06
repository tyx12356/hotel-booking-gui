package com.cjlu.hotel.service;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.LongStayPricing;
import com.cjlu.hotel.model.Room;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

/**
 * Pricing rules: rack rate, long-stay discount, seasonal surcharge and its persistence.
 */
public class PricingServiceTest extends DatabaseTestBase {

    private Room standard() throws Exception {
        return context.rooms().require("101");
    }

    @Test
    public void rackRateIsTheNightlyRateTimesTheNights() throws Exception {
        Room room = standard();
        LocalDate in = LocalDate.now().plusDays(1);

        assertEquals(280.0 * 2, context.pricing().quote(room, in, in.plusDays(2)), 0.001);
    }

    @Test
    public void sevenNightsReceiveTheLongStayDiscount() throws Exception {
        Room room = standard();
        LocalDate in = LocalDate.now().plusDays(1);
        double expected = 280.0 * LongStayPricing.THRESHOLD_NIGHTS * (1 - LongStayPricing.DISCOUNT);

        assertEquals(expected,
                context.pricing().quote(room, in, in.plusDays(LongStayPricing.THRESHOLD_NIGHTS)),
                0.001);
    }

    @Test
    public void sixNightsDoNotReceiveTheDiscount() throws Exception {
        Room room = standard();
        LocalDate in = LocalDate.now().plusDays(1);

        assertEquals(280.0 * 6, context.pricing().quote(room, in, in.plusDays(6)), 0.001);
    }

    @Test
    public void seasonalSurchargeRaisesNewQuotes() throws Exception {
        Room room = standard();
        LocalDate in = LocalDate.now().plusDays(1);

        context.pricing().setSeasonalSurcharge(50);

        assertEquals(280.0 * 2 * 1.5, context.pricing().quote(room, in, in.plusDays(2)), 0.001);
        assertEquals(50.0, context.pricing().getSeasonalSurchargePercent(), 0.001);
    }

    @Test
    public void surchargeSurvivesARestart() throws Exception {
        context.pricing().setSeasonalSurcharge(25);

        restart();

        assertEquals("the setting is stored in the database, not in a field",
                25.0, context.pricing().getSeasonalSurchargePercent(), 0.001);
    }

    @Test(expected = ValidationException.class)
    public void rejectsASurchargeAboveTheMaximum() throws Exception {
        context.pricing().setSeasonalSurcharge(101);
    }
}
