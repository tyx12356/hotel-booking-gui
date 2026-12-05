package com.cjlu.hotel.dao;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.model.RoomClass;
import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Database operations of the booking and payment DAOs.
 *
 * <p>The important case is the first one: a booking row stores only foreign keys, so the DAO
 * has to rebuild the guest and the room. If that join is wrong the whole application shows
 * a booking without a name, which is why it is tested separately from the services.</p>
 */
public class BookingDaoTest extends DatabaseTestBase {

    private Booking createBooking() throws Exception {
        Guest guest = context.guests().register("Ada Lovelace", "13800001234",
                "ID20260001", "ada@example.com");
        LocalDate in = LocalDate.now().plusDays(2);
        return context.bookings().create(guest.getId(), RoomClass.DELUXE, null, in,
                in.plusDays(3));
    }

    @Test
    public void bookingComesBackWithItsGuestAndRoom() throws Exception {
        Booking created = createBooking();

        Booking loaded = context.daos().bookings().findByBookingId(created.getId()).orElseThrow();
        assertNotNull(loaded.getGuest());
        assertEquals("Ada Lovelace", loaded.getGuest().getName());
        assertEquals("Deluxe", loaded.getRoom().getRoomClass().getDisplayName());
        assertEquals(created.getCheckIn(), loaded.getCheckIn());
        assertEquals(created.getCheckOut(), loaded.getCheckOut());
        assertEquals(created.getQuotedTotal(), loaded.getQuotedTotal(), 0.001);
    }

    @Test
    public void findsBookingsByGuestAndByRoom() throws Exception {
        Booking booking = createBooking();

        List<Booking> byGuest = context.daos().bookings()
                .findByGuestId(booking.getGuest().getId());
        assertEquals(1, byGuest.size());

        List<Booking> byRoom = context.daos().bookings()
                .findByRoomNumber(booking.getRoom().getRoomNumber());
        assertEquals(1, byRoom.size());

        assertEquals(0, context.daos().bookings().findByRoomNumber("999").size());
    }

    @Test
    public void storesPaymentsSeparatelyAndFindsThemByBooking() throws Exception {
        Booking booking = createBooking();
        Payment payment = context.bookings().recordPayment(booking.getId(), 250.00,
                PaymentMethod.CARD);

        Payment loaded = context.daos().payments().findById(payment.getId()).orElseThrow();
        assertEquals(booking.getId(), loaded.getBookingId());
        assertEquals(250.00, loaded.getAmount(), 0.001);
        assertEquals(PaymentMethod.CARD, loaded.getMethod());

        assertEquals(1, context.daos().payments().findByBookingId(booking.getId()).size());
        assertEquals(0, context.daos().payments().findByBookingId("BK-9999").size());
    }

    @Test
    public void bookingSurvivesARestartWithItsPayments() throws Exception {
        Booking booking = createBooking();
        context.bookings().recordPayment(booking.getId(), 100.00, PaymentMethod.CASH);

        restart();

        Booking reloaded = context.bookings().require(booking.getId());
        assertEquals(1, reloaded.getPayments().size());
        assertEquals(100.00, reloaded.amountPaid(), 0.001);
        assertTrue(reloaded.balance() > 0);
    }
}
