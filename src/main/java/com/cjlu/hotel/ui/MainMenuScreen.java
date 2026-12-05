package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Staff;

import java.io.PrintStream;

/**
 * Role aware main menu.
 *
 * <p>The optional entries are printed from the account's own permission flags, so the menu
 * cannot drift away from the business rules, and a number that was not offered is still
 * checked before it is used.</p>
 */
public class MainMenuScreen extends AbstractScreen {

    private static final int OPTION_GUESTS = 1;
    private static final int OPTION_ROOMS = 2;
    private static final int OPTION_BOOKINGS = 3;
    private static final int OPTION_PAYMENTS = 4;
    private static final int OPTION_RATES = 5;
    private static final int OPTION_REPORTS = 6;
    private static final int OPTION_LOG_OUT = 8;
    private static final int OPTION_QUIT = 9;

    private final Staff user;

    public MainMenuScreen(AppContext context, InputReader in, PrintStream out, Staff user) {
        super(context, in, out);
        this.user = user;
    }

    @Override
    public String getTitle() {
        return "Main menu";
    }

    /**
     * Draws the menu and dispatches the chosen entry.
     *
     * @return {@code true} to stay signed in; the method never returns {@code false},
     *         because signing out and quitting are signalled as navigation
     * @throws HotelException   when the chosen operation fails
     * @throws NavigationSignal when the user signs out or quits
     */
    @Override
    public boolean show() throws HotelException {
        printHeader();
        out.println("  Signed in as " + user.getName() + " (" + user.getRole() + ")   |   "
                + context.guests().count() + " guest(s), "
                + context.rooms().totalRooms() + " room(s), "
                + context.bookings().all().size() + " booking(s)");
        out.println();
        out.println("   " + OPTION_GUESTS + ") Guests        - register, search, booking history");
        out.println("   " + OPTION_ROOMS + ") Rooms         - room list, price list, availability");
        out.println("   " + OPTION_BOOKINGS + ") Bookings      - create, list, check in / out, cancel");
        out.println("   " + OPTION_PAYMENTS + ") Payments      - show a bill, record a payment");
        if (user.canManageRoomRates()) {
            out.println("   " + OPTION_RATES + ") Rates         - seasonal surcharge  [manager]");
        }
        if (user.canViewReports()) {
            out.println("   " + OPTION_REPORTS + ") Reports       - occupancy and revenue  [manager]");
        }
        out.println("   " + OPTION_LOG_OUT + ") Log out");
        out.println("   " + OPTION_QUIT + ") Quit the program");
        out.println();
        out.println("  (inside any other screen: 0 = back to the previous menu, q = quit)");

        int choice = in.readMenuChoice("  Select an option: ", 0, OPTION_QUIT);
        switch (choice) {
            case 0, OPTION_QUIT -> throw NavigationSignal.quit();
            case OPTION_GUESTS -> new GuestScreen(context, in, out).run();
            case OPTION_ROOMS -> new RoomScreen(context, in, out).run();
            case OPTION_BOOKINGS -> new BookingScreen(context, in, out).run();
            case OPTION_PAYMENTS -> new BillingScreen(context, in, out).run();
            case OPTION_RATES -> openRateSettings();
            case OPTION_REPORTS -> openReports();
            case OPTION_LOG_OUT -> logOut();
            default -> out.println("  ! That option is not available for the "
                    + user.getRole() + " role.");
        }
        return true;
    }

    private void openRateSettings() throws HotelException {
        if (!user.canManageRoomRates()) {
            denyAccess("changing room rates");
            return;
        }
        new RatesScreen(context, in, out).run();
    }

    private void openReports() throws HotelException {
        if (!user.canViewReports()) {
            denyAccess("viewing management reports");
            return;
        }
        new ReportScreen(context, in, out).run();
    }

    private void denyAccess(String action) {
        out.println();
        out.println("  [x] A " + user.getRole() + " is not allowed to perform: " + action + ".");
        breadcrumbPause();
    }

    private void logOut() {
        out.println();
        out.println("  Signing out. All changes have already been saved.");
        throw NavigationSignal.logout();
    }
}
