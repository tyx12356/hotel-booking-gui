package com.cjlu.hotel.exception;

/**
 * A database operation could not be completed.
 *
 * <p>Unlike the business exceptions ({@link ValidationException},
 * {@link RoomNotAvailableException}, ...) this one is <b>unchecked</b>. A failed SQL
 * statement is an infrastructure fault: the receptionist cannot fix it by typing something
 * else, so there is nothing useful to handle at each call site. It is thrown from the DAO
 * layer, propagates through the services unchanged, and is caught once at the window
 * boundary, where the user is told that the operation could not be saved and the action is
 * abandoned without losing the rest of the session.</p>
 */
public class PersistenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenceException(String message) {
        super(message);
    }

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
