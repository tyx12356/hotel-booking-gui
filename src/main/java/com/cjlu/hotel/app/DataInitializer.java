package com.cjlu.hotel.app;

import com.cjlu.hotel.dao.RoomDao;
import com.cjlu.hotel.dao.StaffDao;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Manager;
import com.cjlu.hotel.model.Receptionist;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;

import java.util.List;

/**
 * Creates the opening state of the hotel the first time the program is started.
 *
 * <p>The assignment requires the marker to be able to run the system without any manual
 * configuration, so the nine rooms and the two staff accounts are inserted automatically
 * when their tables are still empty. On every later run the existing rows are left
 * untouched, which is what keeps the data persistent.</p>
 */
public final class DataInitializer {

    /** Login of the seeded front-desk account. */
    public static final String RECEPTIONIST_USERNAME = "reception";
    /** Password of the seeded front-desk account. */
    public static final String RECEPTIONIST_PASSWORD = "reception123";
    /** Login of the seeded management account. */
    public static final String MANAGER_USERNAME = "manager";
    /** Password of the seeded management account. */
    public static final String MANAGER_PASSWORD = "manager123";

    private DataInitializer() {
        // utility class: no instances
    }

    /**
     * Seeds rooms and staff accounts when the corresponding table is still empty.
     *
     * @param rooms the room DAO
     * @param staff the staff DAO
     * @throws HotelException when the seed data cannot be written
     */
    public static void seedIfEmpty(RoomDao rooms, StaffDao staff) throws HotelException {
        if (rooms.count() == 0) {
            for (Room room : initialRooms()) {
                rooms.save(room);
            }
        }
        if (staff.count() == 0) {
            staff.save(new Receptionist("S-0001", "Lin Mei", "13800000001",
                    RECEPTIONIST_USERNAME, RECEPTIONIST_PASSWORD));
            staff.save(new Manager("S-0002", "Zhang Wei", "13800000002",
                    MANAGER_USERNAME, MANAGER_PASSWORD));
        }
    }

    private static List<Room> initialRooms() {
        return List.of(
                Room.create(RoomClass.STANDARD, "101", 1, RoomStatus.AVAILABLE),
                Room.create(RoomClass.STANDARD, "102", 1, RoomStatus.AVAILABLE),
                Room.create(RoomClass.STANDARD, "103", 1, RoomStatus.AVAILABLE),
                Room.create(RoomClass.STANDARD, "104", 1, RoomStatus.AVAILABLE),
                Room.create(RoomClass.DELUXE, "201", 2, RoomStatus.AVAILABLE),
                Room.create(RoomClass.DELUXE, "202", 2, RoomStatus.AVAILABLE),
                Room.create(RoomClass.DELUXE, "203", 2, RoomStatus.AVAILABLE),
                Room.create(RoomClass.SUITE, "301", 3, RoomStatus.AVAILABLE),
                Room.create(RoomClass.SUITE, "302", 3, RoomStatus.AVAILABLE));
    }
}
