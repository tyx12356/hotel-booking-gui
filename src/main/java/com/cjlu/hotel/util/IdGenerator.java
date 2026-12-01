package com.cjlu.hotel.util;

import java.util.Collection;

/**
 * Allocates the human readable identifiers used by the system ({@code G-0001},
 * {@code BK-0007}, ...).
 *
 * <p>The counter can be re-seeded from the identifiers that were read back from disk, so
 * identifiers stay unique across restarts instead of restarting at 1 and colliding with
 * an existing record.</p>
 */
public final class IdGenerator {

    private final String prefix;
    private int counter;

    public IdGenerator(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("id prefix must not be blank");
        }
        this.prefix = prefix.trim();
    }

    /**
     * @return the next identifier, e.g. {@code BK-0003}.
     */
    public synchronized String next() {
        counter++;
        return String.format("%s-%04d", prefix, counter);
    }

    /**
     * Makes sure the next identifier is greater than every identifier already in use.
     *
     * @param existingIds identifiers previously read from the data file
     */
    public synchronized void seedFrom(Collection<String> existingIds) {
        if (existingIds == null) {
            return;
        }
        for (String id : existingIds) {
            int suffix = numericSuffix(id);
            if (suffix > counter) {
                counter = suffix;
            }
        }
    }

    /**
     * @return the trailing digits of an identifier, or {@code 0} when there are none.
     */
    public static int numericSuffix(String id) {
        if (id == null) {
            return 0;
        }
        int position = id.length();
        while (position > 0 && Character.isDigit(id.charAt(position - 1))) {
            position--;
        }
        if (position == id.length()) {
            return 0;
        }
        try {
            return Integer.parseInt(id.substring(position));
        } catch (NumberFormatException oversized) {
            return Integer.MAX_VALUE;
        }
    }
}
