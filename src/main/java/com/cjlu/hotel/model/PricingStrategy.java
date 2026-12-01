package com.cjlu.hotel.model;

import java.time.LocalDate;

/**
 * How the price of a stay is worked out.
 *
 * <p>Iteration 1 hard-coded {@code nights * room.price} inside the booking service, so
 * adding a weekend tariff or a long-stay discount meant editing the service and
 * re-testing everything that called it (Open/Closed Principle violation). Making the
 * rule a first class object means a new policy is a new class and no existing class
 * changes.</p>
 */
public interface PricingStrategy {

    /**
     * @return a short policy description that is stored on the booking for audit.
     */
    String name();

    /**
     * @param room    the room being booked
     * @param checkIn first night of the stay
     * @param checkOut morning the guest leaves (exclusive)
     * @return the total price of the stay
     * @throws IllegalArgumentException when the date range is not a valid stay
     */
    double calculate(Room room, LocalDate checkIn, LocalDate checkOut);
}
