package com.cjlu.hotel.service;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.exception.InvalidStateException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/**
 * Booking life cycle: create, check in, check out, cancel and pay.
 *
 * <p>The check-in case is the one that matters most here. Project 1 changed the room status
 * in memory but only saved the booking row, so after a restart the room still claimed to be
 * available while a guest was in it. This test asserts the status is in the database.</p>
 */
public class BookingServiceTest extends DatabaseTestBase {

    private int sequence;

    private Guest aGuest() throws Exception {
        sequence++;
        return context.guests().register("Guest " + sequence,
                "13800001" + String.format("%03d", sequence),
                "DOC" + String.format("%06d", sequence), null);
    }

    private Booking aBooking(int daysAhead, int nights) throws Exception {
        Guest guest = aGuest();
        LocalDate in = LocalDate.now().plusDays(daysAhead);
        return context.bookings().create(guest.getId(), RoomClass.STANDARD, null, in,
                in.plusDays(nights));
    }

    @Test
    public void creatingABookingAssignsARoomAndFreezesThePrice() throws Exception {
        Booking booking = aBooking(3, 2);

        assertNotNull(booking.getRoom());
        assertEquals(RoomClass.STANDARD, booking.getRoom().getRoomClass());
        assertEquals(560.0, booking.getQuotedTotal(), 0.001);
        assertEquals(BookingStatus.RESERVED, booking.getStatus());
        assertEquals(booking.getId(), context.bookings().require(booking.getId()).getId());
    }

    @Test
    public void checkInMarksTheRoomOccupiedInTheDatabase() throws Exception {
        Booking booking = aBooking(3, 2);
        String roomNumber = booking.getRoom().getRoomNumber();

        context.bookings().checkIn(booking.getId());

        assertEquals(RoomStatus.OCCUPIED,
                context.daos().rooms().findByNumber(roomNumber).orElseThrow().getStatus());

        restart();

        assertEquals("the room status must be persisted, not only changed in memory",
                RoomStatus.OCCUPIED,
                context.daos().rooms().findByNumber(roomNumber).orElseThrow().getStatus());
        assertEquals(BookingStatus.CHECKED_IN,
                context.bookings().require(booking.getId()).getStatus());
    }

    @Test
    public void checkOutIsRefusedWhileMoneyIsOutstanding() throws Exception {
        Booking booking = aBooking(3, 2);
        context.bookings().checkIn(booking.getId());

        try {
            context.bookings().checkOut(booking.getId());
            fail("checking out with an unpaid balance must be refused");
        } catch (InvalidStateException expected) {
            assertEquals(BookingStatus.CHECKED_IN,
                    context.bookings().require(booking.getId()).getStatus());
        }
    }

    @Test
    public void payingTheBalanceAllowsCheckOutAndFreesTheRoom() throws Exception {
        Booking booking = aBooking(3, 2);
        String roomNumber = booking.getRoom().getRoomNumber();
        context.bookings().checkIn(booking.getId());

        context.bookings().recordPayment(booking.getId(), booking.totalAmount(),
                PaymentMethod.CARD);
        context.bookings().checkOut(booking.getId());

        assertEquals(BookingStatus.CHECKED_OUT,
                context.bookings().require(booking.getId()).getStatus());
        assertEquals(RoomStatus.AVAILABLE,
                context.daos().rooms().findByNumber(roomNumber).orElseThrow().getStatus());
    }

    @Test
    public void lateCancellationChargesOneNight() throws Exception {
        Booking booking = aBooking(1, 2);

        Booking cancelled = context.bookings().cancel(booking.getId());

        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        assertEquals("one night at the rack rate", 280.0, cancelled.getCancellationCharge(), 0.001);
        assertEquals(280.0, cancelled.totalAmount(), 0.001);
    }

    @Test
    public void cancellationIsFreeWhenArrivalIsFarAway() throws Exception {
        Booking booking = aBooking(Booking.FREE_CANCELLATION_DAYS + 3, 2);

        Booking cancelled = context.bookings().cancel(booking.getId());

        assertEquals(0.0, cancelled.getCancellationCharge(), 0.001);
    }

    @Test(expected = ValidationException.class)
    public void paymentCannotExceedTheOutstandingBalance() throws Exception {
        Booking booking = aBooking(3, 2);
        context.bookings().recordPayment(booking.getId(), booking.totalAmount() + 50,
                PaymentMethod.CASH);
    }

    @Test(expected = ValidationException.class)
    public void arrivalInThePastIsRefused() throws Exception {
        Guest guest = aGuest();
        LocalDate yesterday = LocalDate.now().minusDays(1);
        context.bookings().create(guest.getId(), RoomClass.STANDARD, null, yesterday,
                yesterday.plusDays(2));
    }
}
