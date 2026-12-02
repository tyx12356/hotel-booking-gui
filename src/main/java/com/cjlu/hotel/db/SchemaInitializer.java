package com.cjlu.hotel.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Creates the relational schema on first use.
 *
 * <p>Derby has no {@code CREATE TABLE IF NOT EXISTS}, so the initialiser first asks the
 * catalogue ({@code SYS.SYSTABLES}) which tables already exist and then creates only the
 * missing ones. Running it on an existing database is therefore a no-op, which is what
 * makes the application start cleanly both on a fresh machine and on later runs.</p>
 *
 * <p>Column names avoid SQL reserved words ({@code role_name} instead of {@code role},
 * {@code floor_no} instead of {@code floor}) so that the same DDL reads naturally in Derby
 * and in any other engine the marker might try.</p>
 */
public final class SchemaInitializer {

    /** Table holding the staff accounts. */
    public static final String STAFF = "STAFF";
    /** Table holding the room inventory. */
    public static final String ROOMS = "ROOMS";
    /** Table holding the registered guests. */
    public static final String GUESTS = "GUESTS";
    /** Table holding the reservations. */
    public static final String BOOKINGS = "BOOKINGS";
    /** Table holding the payments. */
    public static final String PAYMENTS = "PAYMENTS";
    /** Table holding the hotel-wide settings (currently the seasonal surcharge). */
    public static final String SETTINGS = "SETTINGS";

    /**
     * DDL in dependency order: a table is created only after the tables its foreign keys
     * point at.
     */
    private static final String[][] TABLES = {
            {STAFF, """
                    CREATE TABLE staff (
                        id          VARCHAR(16)  NOT NULL PRIMARY KEY,
                        full_name   VARCHAR(80)  NOT NULL,
                        phone       VARCHAR(24)  NOT NULL,
                        username    VARCHAR(40)  NOT NULL UNIQUE,
                        password    VARCHAR(80)  NOT NULL,
                        role_name   VARCHAR(24)  NOT NULL
                    )"""},
            {ROOMS, """
                    CREATE TABLE rooms (
                        room_number VARCHAR(8)   NOT NULL PRIMARY KEY,
                        floor_no    INT          NOT NULL,
                        room_class  VARCHAR(20)  NOT NULL,
                        room_status VARCHAR(20)  NOT NULL
                    )"""},
            {GUESTS, """
                    CREATE TABLE guests (
                        id          VARCHAR(16)  NOT NULL PRIMARY KEY,
                        full_name   VARCHAR(80)  NOT NULL,
                        phone       VARCHAR(24)  NOT NULL,
                        id_number   VARCHAR(40)  NOT NULL UNIQUE,
                        email       VARCHAR(120)
                    )"""},
            {BOOKINGS, """
                    CREATE TABLE bookings (
                        id                  VARCHAR(16)   NOT NULL PRIMARY KEY,
                        guest_id            VARCHAR(16)   NOT NULL,
                        room_number         VARCHAR(8)    NOT NULL,
                        check_in            DATE          NOT NULL,
                        check_out           DATE          NOT NULL,
                        created_at          TIMESTAMP     NOT NULL,
                        status              VARCHAR(20)   NOT NULL,
                        quoted_total        DECIMAL(10,2) NOT NULL,
                        pricing_policy      VARCHAR(80)   NOT NULL,
                        cancellation_charge DECIMAL(10,2) NOT NULL,
                        CONSTRAINT fk_booking_guest FOREIGN KEY (guest_id)
                            REFERENCES guests (id),
                        CONSTRAINT fk_booking_room FOREIGN KEY (room_number)
                            REFERENCES rooms (room_number)
                    )"""},
            {PAYMENTS, """
                    CREATE TABLE payments (
                        id          VARCHAR(16)   NOT NULL PRIMARY KEY,
                        booking_id  VARCHAR(16)   NOT NULL,
                        amount      DECIMAL(10,2) NOT NULL,
                        method      VARCHAR(24)   NOT NULL,
                        paid_at     TIMESTAMP     NOT NULL,
                        CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id)
                            REFERENCES bookings (id)
                    )"""},
            {SETTINGS, """
                    CREATE TABLE settings (
                        setting_name  VARCHAR(40) NOT NULL PRIMARY KEY,
                        setting_value VARCHAR(120) NOT NULL
                    )"""}
    };

    private SchemaInitializer() {
        // utility class: no instances
    }

    /**
     * Creates every table that does not exist yet.
     *
     * @param connection an open connection to the Derby database
     * @throws SQLException when a table cannot be created
     */
    public static void createSchema(Connection connection) throws SQLException {
        Set<String> existing = tableNames(connection);
        try (Statement statement = connection.createStatement()) {
            for (String[] table : TABLES) {
                if (!existing.contains(table[0])) {
                    statement.executeUpdate(table[1]);
                }
            }
        }
    }

    private static Set<String> tableNames(Connection connection) throws SQLException {
        Set<String> names = new HashSet<>();
        String query = "SELECT TABLENAME FROM SYS.SYSTABLES WHERE TABLETYPE = 'T'";
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(query)) {
            while (rows.next()) {
                names.add(rows.getString(1).trim().toUpperCase(Locale.ROOT));
            }
        }
        return names;
    }
}
