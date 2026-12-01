package com.cjlu.hotel.model;

/**
 * The commercial class of a room.
 *
 * <p>Iteration 1 stored the room type as a free-text {@code String}, so a typo such as
 * {@code "Duluxe"} silently produced a room that could never be priced. An {@code enum}
 * makes the set of legal values explicit and type-checked at compile time.</p>
 */
public enum RoomClass {

    STANDARD("Standard"),
    DELUXE("Deluxe"),
    SUITE("Suite");

    private final String displayName;

    RoomClass(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Parses a room class written by a user or stored in a data file.
     *
     * @param text the raw text, case insensitive
     * @return the matching room class
     * @throws IllegalArgumentException when the text is not a known room class
     */
    public static RoomClass parse(String text) {
        if (text != null) {
            for (RoomClass value : values()) {
                if (value.name().equalsIgnoreCase(text.trim())
                        || value.displayName.equalsIgnoreCase(text.trim())) {
                    return value;
                }
            }
        }
        throw new IllegalArgumentException("unknown room class: " + text);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
