package com.cjlu.hotel.exception;

/**
 * An entity was looked up by an identifier that does not exist.
 */
public class EntityNotFoundException extends HotelException {

    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String message) {
        super(message);
    }

    /**
     * Convenience factory used by the services.
     *
     * @param entity e.g. {@code "Guest"}, {@code "Booking"}
     * @param id     the identifier that could not be found
     */
    public static EntityNotFoundException of(String entity, String id) {
        return new EntityNotFoundException("No " + entity + " found with id \"" + id + "\".");
    }
}
