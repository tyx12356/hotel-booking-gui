package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Guest;

import java.io.PrintStream;
import java.util.List;

/**
 * Guest management screen (functional requirements FR-1, FR-2 and FR-13).
 */
public class GuestScreen extends AbstractScreen {

    public GuestScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Guests";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Register a new guest");
        out.println("   2) Search guests");
        out.println("   3) List all guests");
        out.println("   4) Booking history of a guest");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 4);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> registerGuest();
            case 2 -> searchGuests();
            case 3 -> listGuests();
            case 4 -> bookingHistory();
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    private void registerGuest() throws HotelException {
        printSection("Register a new guest");
        String name = in.readText("    Full name             : ", "Full name");
        String phone = in.readText("    Contact phone (digits): ", "Contact phone");
        String idNumber = in.readText("    Identity document no. : ", "Identity document number");
        String email = in.readOptionalText("    E-mail (optional)     : ");

        Guest guest = context.guests().register(name, phone, idNumber, email);
        printSuccess("Guest registered.");
        printInfo(guest.toString());
        breadcrumbPause();
    }

    private void searchGuests() {
        printSection("Search guests");
        String keyword = in.readOptionalText("    Name, phone or guest id (Enter for all): ");
        List<Guest> matches = context.guests().search(keyword);
        printGuestTable(matches);
        breadcrumbPause();
    }

    private void listGuests() {
        printSection("All registered guests");
        printGuestTable(context.guests().all());
        breadcrumbPause();
    }

    private void bookingHistory() throws HotelException {
        printSection("Booking history of a guest");
        String guestId = in.readText("    Guest id (e.g. G-0001): ", "Guest id");
        Guest guest = context.guests().require(guestId);
        List<Booking> history = context.bookings().byGuest(guest.getId());
        out.println();
        printInfo(guest.getName() + " (" + guest.getId() + ", phone " + guest.getPhone() + ")");
        if (history.isEmpty()) {
            printEmpty("bookings for this guest");
        } else {
            out.printf("    %-8s %-14s %-5s %-12s %-12s %10s  %-12s%n",
                    "Ref", "Guest", "Room", "Arrival", "Departure", "Total", "Status");
            for (Booking booking : history) {
                printBookingSummary(booking);
            }
        }
        breadcrumbPause();
    }

    private void printGuestTable(List<Guest> guests) {
        out.println();
        if (guests.isEmpty()) {
            printEmpty("guests");
            return;
        }
        out.printf("    %-8s %-22s %-14s %-14s %-24s%n",
                "Id", "Name", "Phone", "Document", "E-mail");
        for (Guest guest : guests) {
            out.printf("    %-8s %-22s %-14s %-14s %-24s%n",
                    guest.getId(),
                    truncate(guest.getName(), 22),
                    guest.getPhone(),
                    guest.getIdNumber(),
                    truncate(guest.getEmail(), 24));
        }
        out.println();
        printInfo(guests.size() + " guest(s) listed.");
    }
}
