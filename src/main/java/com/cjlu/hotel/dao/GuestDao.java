package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Guest;

import java.util.List;
import java.util.Optional;

/**
 * Data access for registered guests.
 */
public interface GuestDao extends Dao<Guest> {

    /**
     * @param idNumber an identity document number, matched case-insensitively
     * @return the guest registered with that document, if any
     */
    Optional<Guest> findByIdNumber(String idNumber);

    /**
     * @param keyword part of a name, a phone number or a guest id; blank matches everything
     * @return the matching guests, ordered by name
     */
    List<Guest> search(String keyword);
}
