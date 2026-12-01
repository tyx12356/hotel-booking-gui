package com.cjlu.hotel.model;

/**
 * Larger room with a view, suitable for up to three guests.
 */
public class DeluxeRoom extends Room {

    /** Published rack rate for one night. */
    public static final double RATE = 460.00;

    public DeluxeRoom(String roomNumber, int floor, RoomStatus status) {
        super(roomNumber, floor, status);
    }

    @Override
    public RoomClass getRoomClass() {
        return RoomClass.DELUXE;
    }

    @Override
    public double nightlyRate() {
        return RATE;
    }

    @Override
    public int maxOccupancy() {
        return 3;
    }

    @Override
    public String amenities() {
        return "1 king bed, city view, Wi-Fi, TV, minibar";
    }
}
