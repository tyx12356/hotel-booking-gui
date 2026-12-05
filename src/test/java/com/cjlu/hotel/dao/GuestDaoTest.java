package com.cjlu.hotel.dao;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.model.Guest;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Database operations of the guest DAO: insert, update, lookup, search and delete.
 */
public class GuestDaoTest extends DatabaseTestBase {

    private GuestDao guests() {
        return context.daos().guests();
    }

    @Test
    public void savesAndReadsBackAGuest() {
        guests().save(new Guest("G-0001", "Ada Lovelace", "13800001234", "ID20260001",
                "ada@example.com"));

        Guest loaded = guests().findById("G-0001").orElseThrow();
        assertEquals("Ada Lovelace", loaded.getName());
        assertEquals("13800001234", loaded.getPhone());
        assertEquals("ID20260001", loaded.getIdNumber());
        assertEquals("ada@example.com", loaded.getEmail());
        assertEquals(1, guests().count());
    }

    @Test
    public void savingTheSameIdentifierUpdatesInsteadOfDuplicating() {
        guests().save(new Guest("G-0001", "Ada", "13800001234", "ID20260001", null));
        guests().save(new Guest("G-0001", "Ada Lovelace", "13900000000", "ID20260001", null));

        assertEquals("one row, not two", 1, guests().count());
        assertEquals("Ada Lovelace", guests().findById("G-0001").orElseThrow().getName());
        assertEquals("13900000000", guests().findById("G-0001").orElseThrow().getPhone());
    }

    @Test
    public void findsByDocumentIgnoringCase() {
        guests().save(new Guest("G-0001", "Ada Lovelace", "13800001234", "ID20260001", null));

        assertTrue(guests().findByIdNumber("id20260001").isPresent());
        assertFalse(guests().findByIdNumber("ID00000000").isPresent());
    }

    @Test
    public void searchMatchesNamePhoneOrIdentifier() {
        guests().save(new Guest("G-0001", "Ada Lovelace", "13800001234", "ID20260001", null));
        guests().save(new Guest("G-0002", "Grace Hopper", "13900000001", "ID20260002", null));

        assertEquals("by name, case-insensitively", 1, guests().search("Lovelace").size());
        assertEquals("by phone fragment", 1, guests().search("1390").size());
        assertEquals("by identifier fragment", 2, guests().search("g-000").size());
        assertEquals("a blank keyword lists everybody", 2, guests().search("").size());
    }

    @Test
    public void deletesOnlyTheRequestedGuest() {
        guests().save(new Guest("G-0001", "Ada Lovelace", "13800001234", "ID20260001", null));
        guests().save(new Guest("G-0002", "Grace Hopper", "13900000001", "ID20260002", null));

        assertTrue(guests().deleteById("G-0001"));
        assertFalse("deleting twice reports that nothing was removed",
                guests().deleteById("G-0001"));
        assertEquals(1, guests().count());
        assertTrue(guests().findById("G-0002").isPresent());
    }
}
