package com.cjlu.hotel.db;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies the JDBC connection the data-access objects work with.
 *
 * <p>Keeping this behind a one-method interface is what lets the DAO layer be tested
 * against a throw-away Derby database without knowing where the production database
 * lives, and it keeps {@code java.sql.Connection} out of the service layer entirely.</p>
 */
@FunctionalInterface
public interface ConnectionSource {

    /**
     * @return the connection to execute statements on; callers must not close it
     * @throws SQLException when the database cannot be reached
     */
    Connection connection() throws SQLException;
}
