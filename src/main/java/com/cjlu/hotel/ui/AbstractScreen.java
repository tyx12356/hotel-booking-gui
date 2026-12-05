package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.util.Money;

import java.io.PrintStream;

/**
 * Shared behaviour of every console screen.
 *
 * <p>Screens only draw text and read input; all decisions are delegated to the services in
 * {@link AppContext}. That keeps the console replaceable - Project 2 swaps these screens for
 * Swing frames without touching a single rule.</p>
 */
public abstract class AbstractScreen {

    /** Width of the console layout. */
    protected static final int WIDTH = 78;

    protected final AppContext context;
    protected final InputReader in;
    protected final PrintStream out;

    protected AbstractScreen(AppContext context, InputReader in, PrintStream out) {
        this.context = context;
        this.in = in;
        this.out = out;
    }

    /**
     * @return the title shown in the screen header.
     */
    public abstract String getTitle();

    /**
     * Draws the screen and processes one interaction.
     *
     * @return {@code true} to keep this screen open, {@code false} when the user asked to
     *         return to the main menu
     * @throws HotelException   when a business rule rejects the request
     * @throws NavigationSignal when the user quits the program or signs out
     */
    protected abstract boolean show() throws HotelException;

    /**
     * Runs the screen until the user leaves it.
     *
     * <p>This is where the console becomes forgiving: a rejected operation, or a user who
     * presses 0 half way through a form, never throws the user out of the program or even
     * out of the current menu - the message is printed and the same menu is drawn again.</p>
     */
    public final void run() throws HotelException {
        while (true) {
            try {
                if (!show()) {
                    return;
                }
            } catch (NavigationSignal signal) {
                if (signal.getKind() == NavigationSignal.Kind.BACK) {
                    continue; // the user abandoned the operation: redraw this menu
                }
                throw signal; // quit or sign out is handled by the shell
            } catch (HotelException problem) {
                out.println();
                out.println("  [x] " + problem.getMessage());
                in.pressEnter("  Press Enter to continue...");
            }
        }
    }

    protected void printHeader() {
        out.println();
        out.println("=".repeat(WIDTH));
        out.println("  GRAND PALACE HOTEL  -  " + getTitle());
        out.println("=".repeat(WIDTH));
    }

    protected void printNavigationHint() {
        out.println();
        out.println("  (0 = back to the previous menu, q = quit the program)");
    }

    protected void printSection(String heading) {
        out.println();
        out.println("  " + heading);
        out.println("  " + "-".repeat(Math.max(4, heading.length())));
    }

    protected void printSuccess(String message) {
        out.println();
        out.println("  [ok] " + message);
    }

    protected void printInfo(String message) {
        out.println("  " + message);
    }

    protected void printEmpty(String what) {
        out.println();
        out.println("  (no " + what + ")");
    }

    protected void printMoneyLine(String label, double amount) {
        out.printf("    %-34s %14s%n", label, Money.format(amount));
    }

    protected void breadcrumbPause() {
        in.pressEnter("  Press Enter to return...");
    }

    /**
     * Prints a booking in the compact list form.
     */
    protected void printBookingSummary(com.cjlu.hotel.model.Booking booking) {
        out.printf("    %-8s %-14s %-5s %s -> %s  %2d night(s)  %10s  %-12s%n",
                booking.getId(),
                truncate(booking.getGuest().getName(), 14),
                booking.getRoom().getRoomNumber(),
                booking.getCheckIn(),
                booking.getCheckOut(),
                booking.nights(),
                Money.format(booking.totalAmount()),
                booking.getStatus().getDisplayName());
    }

    /**
     * Prints the full detail of one booking, including its payment history. Shared by the
     * booking screen and the billing screen so that a bill always looks the same.
     */
    protected void printBookingDetail(com.cjlu.hotel.model.Booking booking) {
        out.println();
        out.printf("    %-14s %s%n", "Reference", booking.getId());
        out.printf("    %-14s %s (%s), phone %s%n", "Guest", booking.getGuest().getName(),
                booking.getGuest().getId(), booking.getGuest().getPhone());
        out.printf("    %-14s %s  %s%n", "Room", booking.getRoom().getRoomNumber(),
                booking.getRoom().getRoomClass().getDisplayName());
        out.printf("    %-14s %s%n", "Arrival", booking.getCheckIn());
        out.printf("    %-14s %s%n", "Departure", booking.getCheckOut());
        out.printf("    %-14s %d%n", "Nights", booking.nights());
        out.printf("    %-14s %s%n", "Price policy", booking.getPricingPolicy());
        out.printf("    %-14s %s%n", "Status", booking.getStatus().getDisplayName());
        out.printf("    %-14s %s%n", "Booked on", booking.getCreatedAt().toString().replace('T', ' '));
        printMoneyLine("Amount payable", booking.totalAmount());
        if (booking.getCancellationCharge() > 0) {
            printMoneyLine("Late cancellation fee", booking.getCancellationCharge());
        }
        printMoneyLine("Paid so far", booking.amountPaid());
        printMoneyLine("Outstanding", booking.balance());
        if (!booking.getPayments().isEmpty()) {
            out.println();
            out.println("    Payments:");
            for (com.cjlu.hotel.model.Payment payment : booking.getPayments()) {
                out.printf("      %-8s %12s  %-16s %s%n",
                        payment.getId(),
                        Money.format(payment.getAmount()),
                        payment.getMethod().getDisplayName(),
                        payment.getPaidAt().toString().replace('T', ' '));
            }
        }
    }

    protected static String truncate(String text, int length) {
        if (text == null) {
            return "";
        }
        return text.length() <= length ? text : text.substring(0, length - 1) + ".";
    }

    /**
     * Asks the user to pick a room class. Shared by the availability search and the
     * reservation screen so that the two always offer the same classes.
     *
     * @param allowAny when {@code true} an extra "any class" option is offered
     * @return the chosen class, or {@code null} for "any class"
     * @throws NavigationSignal when the user goes back
     */
    protected com.cjlu.hotel.model.RoomClass askRoomClass(boolean allowAny) {
        out.println("    Room class    : 1) Standard   2) Deluxe   3) Suite"
                + (allowAny ? "   4) Any class" : ""));
        int choice = in.readNumber("    Choice        : ", 1, allowAny ? 4 : 3);
        return switch (choice) {
            case 1 -> com.cjlu.hotel.model.RoomClass.STANDARD;
            case 2 -> com.cjlu.hotel.model.RoomClass.DELUXE;
            case 3 -> com.cjlu.hotel.model.RoomClass.SUITE;
            default -> null;
        };
    }

    /**
     * Asks the user to pick a payment method.
     *
     * @throws NavigationSignal when the user goes back
     */
    protected com.cjlu.hotel.model.PaymentMethod askPaymentMethod() {
        out.println("    Method        : 1) Cash   2) Card   3) Bank transfer");
        int choice = in.readNumber("    Choice        : ", 1, 3);
        return switch (choice) {
            case 1 -> com.cjlu.hotel.model.PaymentMethod.CASH;
            case 2 -> com.cjlu.hotel.model.PaymentMethod.CARD;
            default -> com.cjlu.hotel.model.PaymentMethod.BANK_TRANSFER;
        };
    }
}
