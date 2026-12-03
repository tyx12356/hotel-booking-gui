package com.cjlu.hotel.gui;

import com.cjlu.hotel.model.Staff;

/**
 * The contract through which a screen talks to the window that contains it.
 *
 * <p>This is the <b>Mediator</b> of the presentation layer. A screen never holds a
 * reference to another screen: when the guest list changes it asks the mediator to refresh,
 * when a booking is created it asks the mediator to switch to the bookings card, and when
 * the user signs out it asks the mediator to return to the sign-in card. Adding or moving a
 * screen therefore never creates a dependency between two panels.</p>
 */
public interface NavigationMediator {

    /**
     * Shows one of the cards of the content area.
     *
     * @param card the card key, e.g. {@code "bookings"}
     */
    void show(String card);

    /**
     * Reloads the card that is currently visible. Called after an action changed the data.
     */
    void refresh();

    /**
     * Writes a neutral message into the status bar.
     */
    void status(String message);

    /**
     * Writes a problem into the status bar.
     */
    void statusError(String message);

    /**
     * @return the member of staff who is signed in
     */
    Staff user();

    /**
     * Ends the session and returns to the sign-in card.
     */
    void signOut();
}
