package com.cjlu.hotel.service;

import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.util.Money;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

/**
 * Immutable result of a management report (functional requirement FR-11).
 *
 * <p>Modelled as a value object so that the numbers are calculated once, are impossible to
 * change by accident afterwards, and can be rendered by the console without the console
 * having to know how they were derived.</p>
 */
public class OccupancyReport {

    private final LocalDate from;
    private final LocalDate to;
    private final int totalRooms;
    private final int availableRoomNights;
    private final int soldRoomNights;
    private final long bookingsCreated;
    private final long arrivals;
    private final long departures;
    private final long cancellations;
    private final double cancellationFees;
    private final double collectedRevenue;
    private final double outstandingBalance;
    private final Map<RoomClass, Integer> soldNightsByClass;

    OccupancyReport(LocalDate from, LocalDate to, int totalRooms, int availableRoomNights,
                    int soldRoomNights, long bookingsCreated, long arrivals, long departures,
                    long cancellations, double cancellationFees, double collectedRevenue,
                    double outstandingBalance, Map<RoomClass, Integer> soldNightsByClass) {
        this.from = from;
        this.to = to;
        this.totalRooms = totalRooms;
        this.availableRoomNights = availableRoomNights;
        this.soldRoomNights = soldRoomNights;
        this.bookingsCreated = bookingsCreated;
        this.arrivals = arrivals;
        this.departures = departures;
        this.cancellations = cancellations;
        this.cancellationFees = cancellationFees;
        this.collectedRevenue = collectedRevenue;
        this.outstandingBalance = outstandingBalance;
        this.soldNightsByClass = Collections.unmodifiableMap(soldNightsByClass);
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    public int getTotalRooms() {
        return totalRooms;
    }

    public int getAvailableRoomNights() {
        return availableRoomNights;
    }

    public int getSoldRoomNights() {
        return soldRoomNights;
    }

    public long getBookingsCreated() {
        return bookingsCreated;
    }

    public long getArrivals() {
        return arrivals;
    }

    public long getDepartures() {
        return departures;
    }

    public long getCancellations() {
        return cancellations;
    }

    public double getCancellationFees() {
        return cancellationFees;
    }

    public double getCollectedRevenue() {
        return collectedRevenue;
    }

    public double getOutstandingBalance() {
        return outstandingBalance;
    }

    public Map<RoomClass, Integer> getSoldNightsByClass() {
        return soldNightsByClass;
    }

    /**
     * @return occupancy for the period as a percentage of the available room nights.
     */
    public double getOccupancyPercent() {
        if (availableRoomNights == 0) {
            return 0;
        }
        return Math.round(soldRoomNights * 1000.0 / availableRoomNights) / 10.0;
    }

    /**
     * @return average revenue per sold room night.
     */
    public double getAverageDailyRate() {
        if (soldRoomNights == 0) {
            return 0;
        }
        return Money.round(collectedRevenue / soldRoomNights);
    }

    /**
     * @return a printable multi line representation of the report.
     */
    public String render() {
        StringBuilder text = new StringBuilder();
        text.append("Management report for ").append(from).append(" to ").append(to).append('\n');
        text.append(String.format("  Rooms in the hotel ............ %d%n", totalRooms));
        text.append(String.format("  Available room nights ......... %d%n", availableRoomNights));
        text.append(String.format("  Sold room nights .............. %d%n", soldRoomNights));
        text.append(String.format("  Occupancy ..................... %.1f%%%n", getOccupancyPercent()));
        for (RoomClass roomClass : RoomClass.values()) {
            text.append(String.format("      %-9s %d night(s)%n",
                    roomClass.getDisplayName(), soldNightsByClass.getOrDefault(roomClass, 0)));
        }
        text.append(String.format("  Bookings created .............. %d%n", bookingsCreated));
        text.append(String.format("  Arrivals ...................... %d%n", arrivals));
        text.append(String.format("  Departures .................... %d%n", departures));
        text.append(String.format("  Cancellations ................. %d (fees %s)%n",
                cancellations, Money.format(cancellationFees)));
        text.append(String.format("  Revenue collected ............. %s%n", Money.format(collectedRevenue)));
        text.append(String.format("  Average daily rate ............ %s%n", Money.format(getAverageDailyRate())));
        text.append(String.format("  Outstanding across all bookings %s%n", Money.format(outstandingBalance)));
        return text.toString();
    }
}
