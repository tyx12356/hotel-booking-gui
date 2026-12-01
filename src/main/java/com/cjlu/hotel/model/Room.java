package com.cjlu.hotel.model;

import java.util.Locale;
import java.util.Objects;

/**
 * A physical guest room.
 *
 * <p>The nightly rate and the description of a room depend on its class, and that
 * variation is expressed with inheritance plus an abstract method rather than with an
 * {@code if/else} cascade on a type string (iteration 1). Adding a new class of room
 * therefore means adding one subclass and touching no existing code - the Open/Closed
 * Principle.</p>
 */
public abstract class Room implements Identifiable, Comparable<Room> {

    private final String roomNumber;
    private final int floor;
    private RoomStatus status;

    /**
     * @param roomNumber three digit room number, e.g. {@code "204"}
     * @param floor      floor the room is on, 1 or above
     * @param status     current physical status
     */
    protected Room(String roomNumber, int floor, RoomStatus status) {
        if (roomNumber == null || !roomNumber.trim().matches("\\d{3}")) {
            throw new IllegalArgumentException("room number must be exactly three digits");
        }
        if (floor < 1) {
            throw new IllegalArgumentException("floor must be 1 or above");
        }
        this.roomNumber = roomNumber.trim();
        this.floor = floor;
        this.status = Objects.requireNonNull(status, "status");
    }

    /**
     * Factory method that hides the mapping from the persisted {@link RoomClass} tag to
     * the concrete Java class. Callers never need to know the subclass hierarchy.
     */
    public static Room create(RoomClass roomClass, String roomNumber, int floor, RoomStatus status) {
        Objects.requireNonNull(roomClass, "roomClass");
        return switch (roomClass) {
            case STANDARD -> new StandardRoom(roomNumber, floor, status);
            case DELUXE -> new DeluxeRoom(roomNumber, floor, status);
            case SUITE -> new Suite(roomNumber, floor, status);
        };
    }

    @Override
    public String getId() {
        return roomNumber;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public int getFloor() {
        return floor;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    public boolean isAvailable() {
        return status == RoomStatus.AVAILABLE;
    }

    /**
     * @return the commercial class of this room; implemented by each subclass.
     */
    public abstract RoomClass getRoomClass();

    /**
     * @return the price for one night in the hotel currency; implemented by each subclass.
     */
    public abstract double nightlyRate();

    /**
     * @return the maximum number of guests this room may host.
     */
    public abstract int maxOccupancy();

    /**
     * @return a short human readable list of the room's facilities.
     */
    public abstract String amenities();

    /**
     * Compares by nightly rate, then by room number, so that
     * {@code Collections.sort(rooms)} produces a price list.
     */
    @Override
    public int compareTo(Room other) {
        int byRate = Double.compare(this.nightlyRate(), other.nightlyRate());
        return byRate != 0 ? byRate : roomNumber.compareTo(other.roomNumber);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Room)) {
            return false;
        }
        return roomNumber.equals(((Room) other).roomNumber);
    }

    @Override
    public int hashCode() {
        return roomNumber.hashCode();
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "Room %s | %-10s | %7.2f / night | %-14s | max %d | %s",
                roomNumber, getRoomClass(), nightlyRate(), status, maxOccupancy(), amenities());
    }
}
