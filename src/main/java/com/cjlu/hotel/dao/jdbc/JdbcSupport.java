package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.exception.PersistenceException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Shared plumbing of the JDBC data-access objects.
 *
 * <p>Two details matter here. First, the connection is <em>borrowed</em> from the
 * {@link ConnectionSource} and is deliberately <b>not</b> closed by the DAO: it is the one
 * long-lived connection of the embedded database, and closing it in a
 * try-with-resources block would shut the whole application out of its data. Only the
 * statements and result sets are closed. Second, every {@link SQLException} is translated
 * into a {@link PersistenceException} carrying the SQL state, so the upper layers never
 * see a raw JDBC failure.</p>
 */
abstract class JdbcSupport {

    private final ConnectionSource connections;

    protected JdbcSupport(ConnectionSource connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    /**
     * @return the shared connection; do <b>not</b> close it
     */
    protected final Connection connection() {
        try {
            return connections.connection();
        } catch (SQLException failure) {
            throw translate("reach the database", failure);
        }
    }

    /**
     * @param action what the DAO was trying to do, used in the message shown to the user
     */
    protected static PersistenceException translate(String action, SQLException failure) {
        return new PersistenceException("Could not " + action + " (SQL state "
                + failure.getSQLState() + "): " + failure.getMessage(), failure);
    }
}
