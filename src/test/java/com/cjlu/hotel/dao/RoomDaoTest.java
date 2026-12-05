package com.cjlu.hotel.dao;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Database operations of the room DAO, including the grouped count and a status update.
 */
public class RoomDaoTest extends DatabaseTestBase {

    private RoomDao rooms() {
        return context.daos().rooms();
    }

    @Test
    public void seededRoomsAreOrderedByNumber() {
        List<Room> all = rooms().findAll();
        assertEquals(9, all.size());
        assertEquals("101", all.get(0).getRoomNumber());
        assertEquals("302", all.get(all.size() - 1).getRoomNumber());
    }

    @Test
    public void countsRoomsByClass() {
        assertEquals(Integer.valueOf(4), rooms().countByClass().get(RoomClass.STANDARD));
        assertEquals(Integer.valueOf(3), rooms().countByClass().get(RoomClass.DELUXE));
        assertEquals(Integer.valueOf(2), rooms().countByClass().get(RoomClass.SUITE));
    }

    @Test
    public void findsOnlyTheRequestedClass() {
        List<Room> suites = rooms().findByClass(RoomClass.SUITE);
        assertEquals(2, suites.size());
        assertTrue(suites.stream().allMatch(room -> room.getRoomClass() == RoomClass.SUITE));
    }

    @Test
    public void updatingAStatusKeepsOneRowAndChangesTheStatus() {
        Room room = rooms().findByNumber("101").orElseThrow();
        room.setStatus(RoomStatus.OUT_OF_SERVICE);
        rooms().save(room);

        assertEquals("the row is updated, not duplicated", 9, rooms().count());
        assertEquals(RoomStatus.OUT_OF_SERVICE,
                rooms().findByNumber("101").orElseThrow().getStatus());
    }

    @Test
    public void thePersistedRoomKeepsItsClassAndRate() {
        Room room = rooms().findByNumber("301").orElseThrow();
        assertEquals(RoomClass.SUITE, room.getRoomClass());
        assertEquals(880.0, room.nightlyRate(), 0.001);
        assertEquals(3, room.getFloor());
    }
}
