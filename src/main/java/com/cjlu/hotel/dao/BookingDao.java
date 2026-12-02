package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;

import java.util.List;
import java.util.Optional;

/**
 * Data access for reservations.
 *
 * <p>Every query joins the guest and the room, so a booking always comes back as a
 * complete object graph instead of a row of foreign keys the caller has to resolve.</p>
 */
public interface BookingDao extends Dao<Booking> {

    /**
     * @param bookingId the business identifier, e.g. {@code BK-0001}
     * @return the booking, if it exists
     */
    Optional<Booking> findByBookingId(String bookingId);

    /**
     * @param status the status to filter on, or {@code null} for every booking
     * @return the bookings in that status, newest arrival first
     */
    List<Booking> findByStatus(BookingStatus status);

    /**
     * @param guestId a guest identifier
     * @return that guest's bookings, newest arrival first
     */
    List<Booking> findByGuestId(String guestId);

    /**
     * @param roomNumber a room number
     * @return the bookings that ever blocked that room
     */
    List<Booking> findByRoomNumber(String roomNumber);
}
