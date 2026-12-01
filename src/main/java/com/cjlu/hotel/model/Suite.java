package com.cjlu.hotel.model;

/**
 * Two bedroom suite with a separate living room, suitable for up to four guests.
 */
public class Suite extends Room {

    /** Published rack rate for one night. */
    public static final double RATE = 880.00;

    public Suite(String roomNumber, int floor, RoomStatus status) {
        super(roomNumber, floor, status);
    }

    @Override
    public RoomClass getRoomClass() {
        return RoomClass.SUITE;
    }

    @Override
    public double nightlyRate() {
        return RATE;
    }

    @Override
    public int maxOccupancy() {
        return 4;
    }

    @Override
    public String amenities() {
        return "2 bedrooms, living room, sea view, Wi-Fi, TV, minibar, bathtub";
    }
}
