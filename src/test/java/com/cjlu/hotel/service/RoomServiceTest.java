package com.cjlu.hotel.service;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Availability rules: a room is sellable only when it is in service and no booking holds it
 * for an overlapping period.
 */
public class RoomServiceTest extends DatabaseTestBase {

    private Room room101() throws Exception {
        return context.rooms().require("101");
    }

    @Test
    public void aFreeRoomIsBookable() throws Exception {
        Room room = room101();
        LocalDate in = LocalDate.now().plusDays(3);
        assertTrue(context.rooms().isBookable(room, in, in.plusDays(2)));
    }

    @Test
    public void anOverlappingBookingBlocksTheRoom() throws Exception {
        Room room = room101();
        LocalDate in = LocalDate.now().plusDays(3);
        LocalDate out = in.plusDays(3);
        Guest guest = context.guests().register("Ada Lovelace", "13800001234", "ID20260001", null);
        context.bookings().create(guest.getId(), RoomClass.STANDARD, "101", in, out);

        assertFalse("the same nights are taken",
                context.rooms().isBookable(room, in, out));
        assertFalse("a stay starting inside the booking is taken",
                context.rooms().isBookable(room, in.plusDays(1), out.plusDays(1)));
        assertFalse("a stay containing the booking is taken",
                context.rooms().isBookable(room, in.minusDays(1), out.plusDays(1)));
    }

    @Test
    public void theDepartureDayIsFreeAgain() throws Exception {
        Room room = room101();
        LocalDate in = LocalDate.now().plusDays(3);
        LocalDate out = in.plusDays(2);
        Guest guest = context.guests().register("Ada Lovelace", "13800001234", "ID20260001", null);
        context.bookings().create(guest.getId(), RoomClass.STANDARD, "101", in, out);

        assertTrue("check-out is exclusive, so the next stay may start that morning",
                context.rooms().isBookable(room, out, out.plusDays(1)));
    }

    @Test
    public void anOutOfServiceRoomIsNeverBookable() throws Exception {
        Room room = room101();
        context.rooms().takeOutOfService(room);

        LocalDate in = LocalDate.now().plusDays(3);
        assertFalse(context.rooms().isBookable(room, in, in.plusDays(1)));
    }

    @Test
    public void aCancelledBookingReleasesTheRoom() throws Exception {
        Room room = room101();
        LocalDate in = LocalDate.now().plusDays(3);
        LocalDate out = in.plusDays(2);
        Guest guest = context.guests().register("Ada Lovelace", "13800001234", "ID20260001", null);
        var booking = context.bookings().create(guest.getId(), RoomClass.STANDARD, "101", in, out);

        context.bookings().cancel(booking.getId());

        assertTrue(context.rooms().isBookable(room, in, out));
    }
}
