package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.util.Money;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.List;

/**
 * Reservation, arrival, departure and cancellation screen
 * (functional requirements FR-4 to FR-6, FR-8 and FR-14).
 */
public class BookingScreen extends AbstractScreen {

    public BookingScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Bookings";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Create a reservation");
        out.println("   2) List bookings");
        out.println("   3) Find a booking");
        out.println("   4) Check a guest in");
        out.println("   5) Check a guest out");
        out.println("   6) Cancel a reservation");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 6);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> createReservation();
            case 2 -> listBookings();
            case 3 -> findBooking();
            case 4 -> checkIn();
            case 5 -> checkOut();
            case 6 -> cancel();
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    // ------------------------------------------------------------------ FR-4

    private void createReservation() throws HotelException {
        printSection("New reservation");
        String guestId = in.readText("    Guest id (e.g. G-0001)                 : ", "Guest id");
        Guest guest = context.guests().require(guestId);
        printInfo("Guest found: " + guest.getName() + " (" + guest.getPhone() + ")");

        RoomClass roomClass = askRoomClass(false);
        String preferred = in.readOptionalText(
                "    Preferred room (Enter = first available): ");
        LocalDate from = in.readDate("    Arrival   (yyyy-MM-dd / today / +3)    : ");
        LocalDate to = in.readDate("    Departure (yyyy-MM-dd / +1 / +3)       : ");

        Booking booking = context.bookings()
                .create(guest.getId(), roomClass, preferred, from, to);
        printSuccess("Reservation " + booking.getId() + " created for "
                + Money.format(booking.totalAmount()) + ".");
        printBookingDetail(booking);
        breadcrumbPause();
    }

    // ------------------------------------------------------------------ FR-14

    private void listBookings() throws HotelException {
        printSection("List bookings");
        out.println("    1) All bookings");
        out.println("    2) Awaiting arrival (reserved)");
        out.println("    3) In house (checked in)");
        out.println("    4) Departed (checked out)");
        out.println("    5) Cancelled");
        int choice = in.readNumber("    Choice: ", 1, 5);

        List<Booking> selected = switch (choice) {
            case 2 -> context.bookings().byStatus(BookingStatus.RESERVED);
            case 3 -> context.bookings().byStatus(BookingStatus.CHECKED_IN);
            case 4 -> context.bookings().byStatus(BookingStatus.CHECKED_OUT);
            case 5 -> context.bookings().byStatus(BookingStatus.CANCELLED);
            default -> context.bookings().all();
        };
        out.println();
        if (selected.isEmpty()) {
            printEmpty("bookings in that category");
        } else {
            out.printf("    %-8s %-14s %-5s %-12s %-12s %10s  %-12s%n",
                    "Ref", "Guest", "Room", "Arrival", "Departure", "Total", "Status");
            for (Booking booking : selected) {
                printBookingSummary(booking);
            }
            out.println();
            printInfo(selected.size() + " booking(s) listed.");
        }
        breadcrumbPause();
    }

    private void findBooking() throws HotelException {
        printSection("Find a booking");
        String bookingId = in.readText("    Booking reference (e.g. BK-0001): ", "Booking reference");
        Booking booking = context.bookings().require(bookingId);
        printBookingDetail(booking);
        breadcrumbPause();
    }

    // ------------------------------------------------------------------ FR-5

    private void checkIn() throws HotelException {
        printSection("Check a guest in");
        Booking booking = context.bookings().require(
                in.readText("    Booking reference: ", "Booking reference"));
        if (booking.getCheckIn().isAfter(context.bookings().today())) {
            printInfo("Note: the arrival date is " + booking.getCheckIn()
                    + ", this is an early check-in.");
        }
        printBookingDetail(booking);
        if (!in.readConfirmation("    Check this guest in now? (y/n): ")) {
            printInfo("Cancelled.");
            breadcrumbPause();
            return;
        }
        Booking checkedIn = context.bookings().checkIn(booking.getId());
        printSuccess("Guest checked in. Room " + checkedIn.getRoom().getRoomNumber()
                + " is now " + checkedIn.getRoom().getStatus() + ".");
        breadcrumbPause();
    }

    // ------------------------------------------------------------------ FR-6

    private void checkOut() throws HotelException {
        printSection("Check a guest out");
        Booking booking = context.bookings().require(
                in.readText("    Booking reference: ", "Booking reference"));
        printBookingDetail(booking);
        if (!booking.isSettled()) {
            printInfo("[x] The bill is not settled yet: " + Money.format(booking.balance())
                    + " is still outstanding. Record the payment first (menu 4).");
            breadcrumbPause();
            return;
        }
        if (!in.readConfirmation("    Check this guest out now? (y/n): ")) {
            printInfo("Cancelled.");
            breadcrumbPause();
            return;
        }
        Booking checkedOut = context.bookings().checkOut(booking.getId());
        printSuccess("Guest checked out. Room " + checkedOut.getRoom().getRoomNumber()
                + " is now " + checkedOut.getRoom().getStatus() + ".");
        breadcrumbPause();
    }

    // ------------------------------------------------------------------ FR-8

    private void cancel() throws HotelException {
        printSection("Cancel a reservation");
        Booking booking = context.bookings().require(
                in.readText("    Booking reference: ", "Booking reference"));
        printBookingDetail(booking);

        LocalDate today = context.bookings().today();
        double fee = booking.cancellationFee(today);
        if (fee > 0) {
            printInfo(String.format("[!] The arrival on %s is less than %d days away, so a "
                            + "late-cancellation fee of %s applies.",
                    booking.getCheckIn(), Booking.FREE_CANCELLATION_DAYS, Money.format(fee)));
        } else {
            printInfo("Cancelling today is free of charge.");
        }
        if (!in.readConfirmation("    Cancel this reservation? (y/n): ")) {
            printInfo("Cancelled (the reservation is unchanged).");
            breadcrumbPause();
            return;
        }
        Booking cancelled = context.bookings().cancel(booking.getId());
        printSuccess("Reservation " + cancelled.getId() + " is cancelled.");
        if (cancelled.getCancellationCharge() > 0) {
            printInfo("A cancellation fee of "
                    + Money.format(cancelled.getCancellationCharge()) + " is now owed.");
        }
        breadcrumbPause();
    }
}
