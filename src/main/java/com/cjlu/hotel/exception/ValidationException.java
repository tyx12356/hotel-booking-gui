package com.cjlu.hotel.exception;

/**
 * A user supplied value failed a business rule (bad date range, malformed phone
 * number, unknown room class, ...).
 */
public class ValidationException extends HotelException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
