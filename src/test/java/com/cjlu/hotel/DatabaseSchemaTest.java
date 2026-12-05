package com.cjlu.hotel;

import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Checks that the schema is created correctly and that the seed data is not duplicated on a
 * second start.
 */
public class DatabaseSchemaTest extends DatabaseTestBase {

    @Test
    public void createsEveryTableOnFirstUse() throws Exception {
        String query = "SELECT TABLENAME FROM SYS.SYSTABLES WHERE TABLETYPE = 'T'";
        int tables = 0;
        try (Connection connection = DriverManager.getConnection(database.url());
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(query)) {
            while (rows.next()) {
                tables++;
            }
        }
        assertEquals("the five entity tables plus the settings table", 6, tables);
    }

    @Test
    public void seedsNineRoomsAndTwoAccounts() {
        assertEquals(9, context.rooms().totalRooms());
        assertEquals(2, context.daos().staff().count());
    }

    @Test
    public void seedingIsNotRepeatedOnRestart() throws Exception {
        restart();
        assertEquals("rooms must not be seeded twice", 9, context.rooms().totalRooms());
        assertEquals("accounts must not be seeded twice", 2, context.daos().staff().count());
    }

    @Test
    public void foreignKeyRejectsABookingForAnUnknownGuest() throws Exception {
        boolean rejected = false;
        try (Connection connection = DriverManager.getConnection(database.url());
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO bookings (id, guest_id, room_number, check_in,"
                    + " check_out, created_at, status, quoted_total, pricing_policy,"
                    + " cancellation_charge) VALUES ('BK-9999', 'G-9999', '101',"
                    + " DATE('2026-10-01'), DATE('2026-10-03'), TIMESTAMP('2026-10-01 10:00:00'),"
                    + " 'RESERVED', 100.00, 'test', 0.00)");
        } catch (java.sql.SQLException expected) {
            rejected = true;
            assertEquals("SQL state of a foreign key violation", "23503", expected.getSQLState());
        }
        assertTrue("the database must refuse a booking without a guest", rejected);
    }
}
