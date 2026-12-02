package com.cjlu.hotel.dao;

import java.util.Optional;

/**
 * Access to the small key/value table that holds hotel-wide settings.
 *
 * <p>Currently this is only the seasonal surcharge, but keeping it as a table rather than a
 * static field means the value the manager typed is still there after the application is
 * restarted - which the console edition of Project 1 did not manage.</p>
 */
public interface SettingsDao {

    /**
     * @param name the setting name
     * @return the stored value, if the setting has ever been written
     */
    Optional<String> find(String name);

    /**
     * Inserts or replaces one setting.
     *
     * @param name  the setting name
     * @param value the value to store
     */
    void put(String name, String value);
}
