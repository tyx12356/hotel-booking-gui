package com.cjlu.hotel.service;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.exception.DuplicateEntityException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Guest;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Business rules of guest registration.
 */
public class GuestServiceTest extends DatabaseTestBase {

    @Test
    public void registerAllocatesAnIdentifierAndAcceptsAMissingEmail() throws Exception {
        Guest guest = context.guests().register("Ada Lovelace", "13800001234", "ID20260001", null);

        assertEquals("G-0001", guest.getId());
        assertEquals("Ada Lovelace", guest.getName());
        assertNotNull("a missing e-mail becomes the placeholder", guest.getEmail());
    }

    @Test(expected = ValidationException.class)
    public void rejectsABlankName() throws Exception {
        context.guests().register("   ", "13800001234", "ID20260001", null);
    }

    @Test(expected = ValidationException.class)
    public void rejectsAPhoneThatIsNotANumber() throws Exception {
        context.guests().register("Ada Lovelace", "not-a-phone", "ID20260001", null);
    }

    @Test(expected = ValidationException.class)
    public void rejectsADocumentThatIsTooShort() throws Exception {
        context.guests().register("Ada Lovelace", "13800001234", "ID1", null);
    }

    @Test(expected = DuplicateEntityException.class)
    public void rejectsADocumentThatIsAlreadyRegistered() throws Exception {
        context.guests().register("Ada Lovelace", "13800001234", "ID20260001", null);
        context.guests().register("Grace Hopper", "13900000001", "id20260001", null);
    }

    @Test
    public void updateKeepsTheIdentifierAndChangesTheDetails() throws Exception {
        Guest guest = context.guests().register("Ada", "13800001234", "ID20260001", null);

        Guest updated = context.guests().update(guest.getId(), "Ada Lovelace", "13900000009",
                "ID20260009", "ada@example.com");

        assertEquals(guest.getId(), updated.getId());
        assertEquals(1, context.guests().count());
        assertEquals("Ada Lovelace", context.guests().require(guest.getId()).getName());
        assertEquals("ID20260009", context.guests().require(guest.getId()).getIdNumber());
    }

    @Test(expected = DuplicateEntityException.class)
    public void updateRejectsADocumentThatBelongsToAnotherGuest() throws Exception {
        Guest first = context.guests().register("Ada", "13800001234", "ID20260001", null);
        context.guests().register("Grace", "13900000001", "ID20260002", null);

        context.guests().update(first.getId(), "Ada", "13800001234", "ID20260002", null);
    }

    @Test
    public void guestsSurviveARestart() throws Exception {
        context.guests().register("Ada Lovelace", "13800001234", "ID20260001", "ada@example.com");

        restart();

        assertEquals(1, context.guests().count());
        assertTrue(context.guests().findById("G-0001").isPresent());
        assertEquals("ada@example.com",
                context.guests().require("G-0001").getEmail());
    }
}
