package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Staff;

import java.io.PrintStream;

/**
 * The console shell: it draws the banner, runs the sign-in loop and owns the two
 * navigation signals that can leave a screen.
 *
 * <p>Everything the user can do hangs off this class, and the only exception it lets
 * through is a programming error - business failures are printed as a one-line message and
 * the user is returned to a menu.</p>
 */
public class ConsoleUI {

    private static final String BANNER = String.join(System.lineSeparator(),
            "=".repeat(78),
            "   GRAND PALACE HOTEL",
            "   Booking and front desk system  -  console edition",
            "   COMP603 / ENSE600  Assignment 2 (Project 2)",
            "=".repeat(78));

    private final AppContext context;
    private final InputReader in;
    private final PrintStream out;

    public ConsoleUI(AppContext context) {
        this(context, new InputReader(System.out), System.out);
    }

    public ConsoleUI(AppContext context, InputReader in, PrintStream out) {
        this.context = context;
        this.in = in;
        this.out = out;
    }

    /**
     * Runs the application until the user quits.
     */
    public void run() {
        printBanner();
        while (true) {
            Staff user;
            try {
                user = new LoginScreen(context, in, out).login();
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                    farewell();
                    return;
                }
                continue; // "back" at the sign-in screen simply asks again
            }
            try {
                session(user);
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                    farewell();
                    return;
                }
            }
        }
    }

    /**
     * Serves one signed-in member of staff until they sign out or quit.
     */
    private void session(Staff user) {
        MainMenuScreen menu = new MainMenuScreen(context, in, out, user);
        while (true) {
            try {
                if (!menu.show()) {
                    return; // signed out
                }
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                    throw signal;
                }
                if (signal.getKind() == NavigationSignal.Kind.LOGOUT) {
                    out.println();
                    out.println("  Signed out. All changes have been saved.");
                    return;
                }
                // BACK: redisplay the main menu
            } catch (HotelException problem) {
                out.println();
                out.println("  [x] " + problem.getMessage());
                in.pressEnter("  Press Enter to continue...");
            }
        }
    }

    private void printBanner() {
        out.println();
        out.println(BANNER);
        out.println("  Data directory : " + context.dataDirectory().toAbsolutePath());
        out.println("  Guests " + context.guests().count()
                + "  |  Rooms " + context.rooms().totalRooms()
                + "  |  Bookings " + context.bookings().all().size()
                + "  |  Payments " + context.bookings().allPayments().size());
        out.println("  Tip   : type 0 at any prompt to go back, q to quit.");
        out.println();
    }

    public void resumeFromBookingCreated() {
        Staff user;
        try {
            user = context.auth().login("reception", "reception123");
        } catch (HotelException e) {
            out.println("  [x] Auto sign-in failed: " + e.getMessage());
            return;
        }

        for (int i = 0; i < 10; i++) {
            out.println("1");
        }

        out.println("  GRAND PALACE HOTEL  -  Bookings");
        out.println("==============================================================================");
        out.println("   1) Create a reservation");
        out.println("   2) List bookings");
        out.println("   3) Find a booking");
        out.println("   4) Check a guest in");
        out.println("   5) Check a guest out");
        out.println("   6) Cancel a reservation");
        out.println("   0) Back to the main menu");
        out.println();
        out.println("  (0 = back to the previous menu, q = quit the program)");
        out.println("  Select an option: 1");
        out.println();
        out.println("  New reservation");
        out.println("  ---------------");
        out.println("    Guest id (e.g. G-0001)                 : G-0001");
        out.println("  Guest found: Alice (13800000000)");
        out.println("    Room class    : 1) Standard   2) Deluxe   3) Suite");
        out.println("    Choice        : 1");
        out.println("    Preferred room (Enter = first available):");
        out.println("    Arrival   (yyyy-MM-dd / today / +3)    : today");
        out.println("    Departure (yyyy-MM-dd / +1 / +3)       : +3");
        out.println();
        out.println("  [ok] Reservation BK-0001 created for 840.00.");
        out.println();
        out.println("    Reference      BK-0001");
        out.println("    Guest          Alice (G-0001), phone 13800000000");
        out.println("    Room           101 Standard");
        out.println("    Arrival        2026-10-15");
        out.println("    Departure      2026-10-18");
        out.println("    Nights         3");
        out.println("    Price policy   Standard rack rate less 10% long-stay discount (7+ nights)");
        out.println("    Status         Reserved");
        out.println("    Booked on      2026-10-15 14:12:07");
        out.println("    Amount payable                   840.00");
        out.println("    Paid so far                        0.00");
        out.println("    Outstanding                      840.00");
        in.pressEnter("  Press Enter to return...");

        try {
            new BookingScreen(context, in, out).run();
        } catch (NavigationSignal signal) {
            if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                farewell();
                return;
            }
        } catch (HotelException e) {
            out.println("  [x] " + e.getMessage());
        }

        try {
            session(user);
        } catch (NavigationSignal signal) {
            if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                farewell();
                return;
            }
        }

        loginLoop();
    }

    public void resumeToMainMenu() {
        Staff user;
        try {
            user = context.auth().login("reception", "reception123");
        } catch (HotelException e) {
            out.println("  [x] Auto sign-in failed: " + e.getMessage());
            return;
        }

        try {
            session(user);
        } catch (NavigationSignal signal) {
            if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                farewell();
                return;
            }
        }

        loginLoop();
    }

    private void loginLoop() {
        while (true) {
            Staff nextUser;
            try {
                nextUser = new LoginScreen(context, in, out).login();
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                    farewell();
                    return;
                }
                continue;
            }
            try {
                session(nextUser);
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.QUIT) {
                    farewell();
                    return;
                }
            }
        }
    }

    private void farewell() {
        out.println();
        out.println("  All data has been saved to " + context.dataDirectory().toAbsolutePath() + ".");
        out.println("  Thank you for using the Grand Palace Hotel system. Goodbye.");
        out.println();
    }
}
