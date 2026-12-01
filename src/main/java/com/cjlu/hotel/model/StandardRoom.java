package com.cjlu.hotel.model;

/**
 * Entry level room: one queen bed, suitable for one or two guests.
 */
public class StandardRoom extends Room {

    /** Published rack rate for one night. */
    public static final double RATE = 280.00;

    public StandardRoom(String roomNumber, int floor, RoomStatus status) {
        super(roomNumber, floor, status);
    }

    @Override
    public RoomClass getRoomClass() {
        return RoomClass.STANDARD;
    }

    @Override
    public double nightlyRate() {
        return RATE;
    }

    @Override
    public int maxOccupancy() {
        return 2;
    }

    @Override
    public String amenities() {
        return "1 queen bed, Wi-Fi, TV";
    }
}
