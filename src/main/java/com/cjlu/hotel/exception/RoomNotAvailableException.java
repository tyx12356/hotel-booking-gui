package com.cjlu.hotel.exception;

/**
 * No room of the requested class is free for the requested dates.
 */
public class RoomNotAvailableException extends HotelException {

    private static final long serialVersionUID = 1L;

    public RoomNotAvailableException(String message) {
        super(message);
    }
}
