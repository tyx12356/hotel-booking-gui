package com.cjlu.hotel.exception;

/**
 * An operation was requested that the current state of the entity does not allow,
 * for example checking out a booking that was cancelled.
 */
public class InvalidStateException extends HotelException {

    private static final long serialVersionUID = 1L;

    public InvalidStateException(String message) {
        super(message);
    }
}
