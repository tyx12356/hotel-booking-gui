package com.cjlu.hotel.model;

/**
 * Physical availability of a room right now.
 */
public enum RoomStatus {

    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    OUT_OF_SERVICE("Out of service");

    private final String displayName;

    RoomStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
