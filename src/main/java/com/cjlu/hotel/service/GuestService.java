package com.cjlu.hotel.service;

import com.cjlu.hotel.exception.DuplicateEntityException;
import com.cjlu.hotel.exception.EntityNotFoundException;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.dao.GuestDao;
import com.cjlu.hotel.util.IdGenerator;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Guest registration and lookup (functional requirement FR-1 and FR-2).
 *
 * <p>The service owns the rules that must not be spread over the user interface: what a
 * valid guest looks like, that one identity document may only be registered once, and that
 * every accepted change is written to disk immediately.</p>
 */
public class GuestService {

    private final GuestDao guests;
    private final IdGenerator ids = new IdGenerator("G");

    public GuestService(GuestDao guests) {
        this.guests = guests;
        ids.seedFrom(guests.findAll().stream().map(Guest::getId).collect(Collectors.toList()));
    }

    /**
     * Registers a new guest.
     *
     * @param name     full name
     * @param phone    contact telephone number
     * @param idNumber identity document number, unique per guest
     * @param email    e-mail address, may be blank
     * @return the stored guest, including its new identifier
     * @throws ValidationException        when a value breaks a rule
     * @throws DuplicateEntityException   when the identity document is already registered
     * @throws HotelException             when the record could not be saved
     */
    public Guest register(String name, String phone, String idNumber, String email)
            throws HotelException {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Guest name is required.");
        }
        if (phone == null || phone.isBlank()) {
            throw new ValidationException("Contact phone number is required.");
        }
        if (idNumber == null || idNumber.isBlank()) {
            throw new ValidationException("Identity document number is required.");
        }
        Optional<Guest> existing = guests.findByIdNumber(idNumber);
        if (existing.isPresent()) {
            throw new DuplicateEntityException("Guest \"" + existing.get().getName()
                    + "\" is already registered with document " + existing.get().getIdNumber()
                    + " (id " + existing.get().getId() + ").");
        }
        Guest guest;
        try {
            guest = new Guest(ids.next(), name, phone, idNumber, email);
        } catch (IllegalArgumentException invalid) {
            throw new ValidationException(invalid.getMessage(), invalid);
        }
        guests.save(guest);
        return guest;
    }

    /**
     * Changes the details of an existing guest.
     *
     * <p>The identifier is never changed: the bookings of that guest keep pointing at the
     * same row. The identity document may be corrected, but not to a document that already
     * belongs to somebody else.</p>
     *
     * @param guestId  the guest to change
     * @param name     the corrected name
     * @param phone    the corrected telephone number
     * @param idNumber the corrected identity document
     * @param email    the corrected e-mail address, or blank
     * @return the stored guest
     * @throws ValidationException      when a value breaks a rule
     * @throws DuplicateEntityException when the document belongs to another guest
     * @throws EntityNotFoundException  when the guest does not exist
     */
    public Guest update(String guestId, String name, String phone, String idNumber, String email)
            throws HotelException {
        Guest existing = require(guestId);
        if (name == null || name.isBlank()) {
            throw new ValidationException("Guest name is required.");
        }
        if (phone == null || phone.isBlank()) {
            throw new ValidationException("Contact phone number is required.");
        }
        if (idNumber == null || idNumber.isBlank()) {
            throw new ValidationException("Identity document number is required.");
        }
        Optional<Guest> clash = guests.findByIdNumber(idNumber);
        if (clash.isPresent() && !clash.get().getId().equals(existing.getId())) {
            throw new DuplicateEntityException("Guest \"" + clash.get().getName()
                    + "\" is already registered with document " + clash.get().getIdNumber()
                    + " (id " + clash.get().getId() + ").");
        }
        Guest updated;
        try {
            updated = new Guest(existing.getId(), name, phone, idNumber, email);
        } catch (IllegalArgumentException invalid) {
            throw new ValidationException(invalid.getMessage(), invalid);
        }
        guests.save(updated);
        return updated;
    }

    /**
     * @param guestId a guest identifier
     * @return the guest
     * @throws EntityNotFoundException when no such guest exists
     */
    public Guest require(String guestId) throws HotelException {
        return findById(guestId).orElseThrow(() ->
                EntityNotFoundException.of("guest", guestId == null ? "" : guestId.trim()));
    }

    /**
     * @param guestId a guest identifier
     * @return the guest, if it exists
     */
    public Optional<Guest> findById(String guestId) {
        if (guestId == null || guestId.isBlank()) {
            return Optional.empty();
        }
        return guests.findById(guestId.trim().toUpperCase());
    }

    /**
     * @param keyword part of a name, phone number or guest id; blank matches everything
     * @return the matching guests, sorted by name
     */
    public List<Guest> search(String keyword) {
        return guests.search(keyword).stream()
                .sorted((left, right) -> left.getName().compareToIgnoreCase(right.getName()))
                .collect(Collectors.toList());
    }

    /**
     * @return every registered guest, sorted by identifier
     */
    public List<Guest> all() {
        return guests.findAll().stream()
                .sorted((left, right) -> left.getId().compareTo(right.getId()))
                .collect(Collectors.toList());
    }

    /**
     * @return how many guests are stored
     */
    public int count() {
        return guests.count();
    }
}
