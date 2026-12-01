package com.cjlu.hotel.exception;

/**
 * A guest was registered with an identity document that already exists.
 */
public class DuplicateEntityException extends HotelException {

    private static final long serialVersionUID = 1L;

    public DuplicateEntityException(String message) {
        super(message);
    }
}
