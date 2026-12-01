package com.cjlu.hotel.exception;

/**
 * Root of the checked exception hierarchy of the system.
 *
 * <p>Everything the front desk can get wrong - an unknown guest, a sold-out room, a
 * nonsensical date range - is signalled with a subclass of {@code HotelException}. The
 * console layer catches this one type and prints a friendly message, so no stack trace
 * ever reaches the user (Component 1.3: "the program must be robust").</p>
 */
public class HotelException extends Exception {

    private static final long serialVersionUID = 1L;

    public HotelException(String message) {
        super(message);
    }

    public HotelException(String message, Throwable cause) {
        super(message, cause);
    }
}
