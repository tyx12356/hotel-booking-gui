package com.cjlu.hotel.model;

/**
 * Life cycle of a booking.
 *
 * <pre>
 *   RESERVED ---- checkIn() ----> CHECKED_IN ---- checkOut() ----> CHECKED_OUT
 *      |                              |
 *      +--------- cancel() -----------+
 *                     |
 *                 CANCELLED
 * </pre>
 *
 * <p>Keeping the allowed transitions in one place (instead of comparing magic strings
 * such as {@code "checked-in"} all over the code) is what makes the front desk
 * operations safe to change.</p>
 */
public enum BookingStatus {

    RESERVED("Reserved"),
    CHECKED_IN("Checked in"),
    CHECKED_OUT("Checked out"),
    CANCELLED("Cancelled");

    private final String displayName;

    BookingStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return {@code true} if the room is still held by this booking.
     */
    public boolean holdsRoom() {
        return this == RESERVED || this == CHECKED_IN;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
