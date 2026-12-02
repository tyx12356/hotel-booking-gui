package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Payment;

import java.util.List;

/**
 * Data access for the payment ledger.
 */
public interface PaymentDao extends Dao<Payment> {

    /**
     * @param bookingId a booking identifier
     * @return the payments received for that booking, oldest first
     */
    List<Payment> findByBookingId(String bookingId);
}
