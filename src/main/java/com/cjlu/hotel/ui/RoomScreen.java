package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.util.Money;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Room and availability screen (functional requirement FR-3).
 */
public class RoomScreen extends AbstractScreen {

    public RoomScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Rooms";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Room list (ordered by room number)");
        out.println("   2) Price list (ordered by nightly rate)");
        out.println("   3) Find available rooms for a period");
        out.println("   4) Inventory summary");
        out.println("   5) Take a room out of service");
        out.println("   6) Return a room to service");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 6);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> listByNumber();
            case 2 -> listByRate();
            case 3 -> findAvailable();
            case 4 -> inventory();
            case 5 -> takeOutOfService();
            case 6 -> returnToService();
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    private void listByNumber() {
        printSection("Room list");
        printRoomTable(context.rooms().all());
        breadcrumbPause();
    }

    private void listByRate() {
        printSection("Price list - cheapest first");
        printRoomTable(context.rooms().priceList());
        breadcrumbPause();
    }

    private void findAvailable() throws HotelException {
        printSection("Find available rooms");
        RoomClass roomClass = askRoomClass(true);
        LocalDate from = in.readDate("    Arrival   (yyyy-MM-dd / today / +3): ");
        LocalDate to = in.readDate("    Departure (yyyy-MM-dd / +3)       : ");
        if (!to.isAfter(from)) {
            printInfo("[x] The departure date must be after the arrival date.");
            breadcrumbPause();
            return;
        }
        int nights = (int) ChronoUnit.DAYS.between(from, to);
        List<Room> available = context.rooms().bookableRooms(roomClass, from, to);
        out.println();
        printInfo(String.format("%d room(s) available from %s to %s (%d night(s)):%n",
                available.size(), from, to, nights));
        out.println();
        if (available.isEmpty()) {
            printEmpty("available rooms for that period");
        } else {
            out.printf("    %-6s %-10s %12s %12s   %s%n",
                    "Room", "Class", "Per night", "For " + nights + " night(s)", "Facilities");
            for (Room room : available) {
                out.printf("    %-6s %-10s %12s %12s   %s%n",
                        room.getRoomNumber(),
                        room.getRoomClass().getDisplayName(),
                        Money.format(room.nightlyRate()),
                        Money.format(context.pricing().quote(room, from, to)),
                        truncate(room.amenities(), 34));
            }
        }
        breadcrumbPause();
    }

    private void inventory() {
        printSection("Inventory summary");
        Map<RoomClass, Integer> counts = context.rooms().inventory();
        int total = 0;
        for (RoomClass roomClass : RoomClass.values()) {
            int count = counts.getOrDefault(roomClass, 0);
            total += count;
            out.printf("    %-10s %2d room(s)%n", roomClass.getDisplayName(), count);
        }
        out.printf("    %-10s %2d room(s)%n", "TOTAL", total);
        out.println();
        printInfo("Current pricing policy: " + context.pricing().describeCurrentPolicy());
        breadcrumbPause();
    }

    private void takeOutOfService() throws HotelException {
        printSection("Take a room out of service");
        String roomNumber = in.readText("    Room number (e.g. 101): ", "Room number");
        Room room = context.rooms().require(roomNumber);
        if (!in.readConfirmation("    Take room " + room.getRoomNumber()
                + " out of service? (y/n): ")) {
            printInfo("Cancelled.");
            breadcrumbPause();
            return;
        }
        context.rooms().takeOutOfService(room);
        printSuccess("Room " + room.getRoomNumber() + " is now " + room.getStatus() + ".");
        breadcrumbPause();
    }

    private void returnToService() throws HotelException {
        printSection("Return a room to service");
        String roomNumber = in.readText("    Room number (e.g. 101): ", "Room number");
        Room room = context.rooms().require(roomNumber);
        context.rooms().returnToService(room);
        printSuccess("Room " + room.getRoomNumber() + " is now " + room.getStatus() + ".");
        breadcrumbPause();
    }

    private void printRoomTable(List<Room> rooms) {
        out.println();
        if (rooms.isEmpty()) {
            printEmpty("rooms");
            return;
        }
        out.printf("    %-6s %-5s %-10s %12s %-16s %3s   %s%n",
                "Room", "Floor", "Class", "Per night", "Status", "Max", "Facilities");
        for (Room room : rooms) {
            out.printf("    %-6s %-5d %-10s %12s %-16s %3d   %s%n",
                    room.getRoomNumber(),
                    room.getFloor(),
                    room.getRoomClass().getDisplayName(),
                    Money.format(room.nightlyRate()),
                    room.getStatus().getDisplayName(),
                    room.maxOccupancy(),
                    truncate(room.amenities(), 40));
        }
        out.println();
        printInfo(rooms.size() + " room(s) listed.");
    }
}
