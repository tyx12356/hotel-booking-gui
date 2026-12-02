package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Staff;

import java.util.Optional;

/**
 * Data access for staff accounts.
 */
public interface StaffDao extends Dao<Staff> {

    /**
     * @param username the login name, matched case-insensitively
     * @return the account, if it exists
     */
    Optional<Staff> findByUsername(String username);
}
