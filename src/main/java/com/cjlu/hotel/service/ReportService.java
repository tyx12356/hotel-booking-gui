package com.cjlu.hotel.service;

import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.dao.BookingDao;
import com.cjlu.hotel.dao.PaymentDao;
import com.cjlu.hotel.dao.RoomDao;
import com.cjlu.hotel.util.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;

/**
 * Occupancy and revenue reporting for the manager role (functional requirement FR-11).
 *
 * <p>Reporting is read-only and kept away from {@link BookingService} so that the code that
 * changes money and the code that reports on it can be reasoned about separately (Single
 * Responsibility Principle).</p>
 */
public class ReportService {

    private final RoomDao rooms;
    private final BookingDao bookings;
    private final PaymentDao payments;

    public ReportService(RoomDao rooms, BookingDao bookings, PaymentDao payments) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.payments = payments;
    }

    /**
     * Builds the management report for an inclusive period.
     *
     * @param from first day of the period
     * @param to   last day of the period
     * @throws ValidationException when the period is empty or reversed
     */
    public OccupancyReport occupancyAndRevenue(LocalDate from, LocalDate to) throws ValidationException {
        if (from == null || to == null) {
            throw new ValidationException("Both the start and the end of the period are required.");
        }
        if (to.isBefore(from)) {
            throw new ValidationException("The end of the period must not be before its start.");
        }

        long days = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate exclusiveEnd = to.plusDays(1);

        int totalRooms = rooms.count();
        int availableRoomNights = (int) (totalRooms * days);
        int soldRoomNights = 0;
        Map<RoomClass, Integer> soldNightsByClass = new EnumMap<>(RoomClass.class);
        for (RoomClass roomClass : RoomClass.values()) {
            soldNightsByClass.put(roomClass, 0);
        }

        long bookingsCreated = 0;
        long arrivals = 0;
        long departures = 0;
        long cancellations = 0;
        double cancellationFees = 0;

        for (Booking booking : bookings.findAll()) {
            LocalDateTime created = booking.getCreatedAt();
            if (!created.toLocalDate().isBefore(from) && !created.toLocalDate().isAfter(to)) {
                bookingsCreated++;
            }
            if (withinPeriod(booking.getCheckIn(), from, to)) {
                arrivals++;
                if (booking.getStatus() == BookingStatus.CANCELLED) {
                    cancellations++;
                    cancellationFees += booking.getCancellationCharge();
                }
            }
            if (withinPeriod(booking.getCheckOut(), from, to)) {
                departures++;
            }
            if (booking.getStatus() == BookingStatus.CANCELLED) {
                continue; // a cancelled stay never occupies a room
            }
            int nights = overlapNights(booking, from, exclusiveEnd);
            if (nights > 0) {
                soldRoomNights += nights;
                soldNightsByClass.merge(booking.getRoom().getRoomClass(), nights, Integer::sum);
            }
        }

        double collectedRevenue = 0;
        for (Payment payment : payments.findAll()) {
            if (withinPeriod(payment.getPaidAt().toLocalDate(), from, to)) {
                collectedRevenue += payment.getAmount();
            }
        }

        double outstanding = 0;
        for (Booking booking : bookings.findAll()) {
            outstanding += booking.balance();
        }

        return new OccupancyReport(from, to, totalRooms, availableRoomNights, soldRoomNights,
                bookingsCreated, arrivals, departures, cancellations, Money.round(cancellationFees),
                Money.round(collectedRevenue), Money.round(outstanding), soldNightsByClass);
    }

    private static boolean withinPeriod(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    /**
     * @return how many nights of the booking fall inside {@code [from, to)}.
     */
    private static int overlapNights(Booking booking, LocalDate from, LocalDate to) {
        LocalDate start = booking.getCheckIn().isBefore(from) ? from : booking.getCheckIn();
        LocalDate end = booking.getCheckOut().isAfter(to) ? to : booking.getCheckOut();
        if (!end.isAfter(start)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(start, end);
    }
}
