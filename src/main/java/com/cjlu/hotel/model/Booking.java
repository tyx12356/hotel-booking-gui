package com.cjlu.hotel.model;

import com.cjlu.hotel.util.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A reservation of one room by one guest for a date range.
 *
 * <p>Compared with iteration 1 this class no longer stores the guest as a {@code String}
 * name or the payment as a {@code double}: it <em>has a</em> {@link Guest}, <em>has a</em>
 * {@link Room} and <em>has many</em> {@link Payment}s. Referential integrity therefore comes
 * from the type system instead of from careful string handling.</p>
 *
 * <p>The class also owns its life cycle: the status can only move along the legal
 * transitions, which is checked inside {@link #checkIn()}, {@link #checkOut()} and
 * {@link #cancel()} rather than by the caller.</p>
 */
public class Booking implements Identifiable, Payable {

    /** Tolerance used when comparing monetary values. */
    private static final double EPSILON = 0.005;

    /**
     * A reservation may be cancelled free of charge until this many days before arrival.
     * Cancelling later is charged at one night's rate, which is the standard trade-off
     * between protecting the hotel from empty rooms and staying fair to the guest.
     */
    public static final int FREE_CANCELLATION_DAYS = 2;

    private final String bookingId;
    private final Guest guest;
    private final Room room;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final LocalDateTime createdAt;
    private final double quotedTotal;
    private final String pricingPolicy;

    private BookingStatus status;
    private double cancellationCharge;
    private final List<Payment> payments = new ArrayList<>();

    /**
     * @param bookingId     business identifier, e.g. {@code BK-0001}
     * @param guest         the guest who owns the reservation
     * @param room          the room that is held for the stay
     * @param checkIn       first night of the stay
     * @param checkOut      departure morning, exclusive
     * @param quotedTotal   price frozen at reservation time
     * @param pricingPolicy name of the pricing rule that produced {@code quotedTotal}
     */
    public Booking(String bookingId, Guest guest, Room room, LocalDate checkIn, LocalDate checkOut,
                   LocalDateTime createdAt, double quotedTotal, String pricingPolicy) {
        this(bookingId, guest, room, checkIn, checkOut, createdAt, quotedTotal, pricingPolicy,
                BookingStatus.RESERVED, 0.0);
    }

    /**
     * Rehydration constructor used by the persistence layer to rebuild a booking that was
     * already validated when it was saved. Application code must use the constructor above
     * and drive the life cycle through {@link #checkIn()}, {@link #checkOut()} and
     * {@link #cancel(LocalDate)}.
     *
     * @param status             the status the booking had when it was written to disk
     * @param cancellationCharge the late-cancellation fee that was charged, or zero
     */
    public Booking(String bookingId, Guest guest, Room room, LocalDate checkIn, LocalDate checkOut,
                   LocalDateTime createdAt, double quotedTotal, String pricingPolicy,
                   BookingStatus status, double cancellationCharge) {
        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException("booking id must not be blank");
        }
        this.guest = Objects.requireNonNull(guest, "guest");
        this.room = Objects.requireNonNull(room, "room");
        this.checkIn = Objects.requireNonNull(checkIn, "checkIn");
        this.checkOut = Objects.requireNonNull(checkOut, "checkOut");
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("check-out must be after check-in");
        }
        this.bookingId = bookingId.trim();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        if (quotedTotal < 0) {
            throw new IllegalArgumentException("quoted total must not be negative");
        }
        if (cancellationCharge < 0) {
            throw new IllegalArgumentException("cancellation charge must not be negative");
        }
        this.quotedTotal = Money.round(quotedTotal);
        this.pricingPolicy = pricingPolicy == null ? "Standard rack rate" : pricingPolicy;
        this.status = Objects.requireNonNull(status, "status");
        this.cancellationCharge = Money.round(cancellationCharge);
    }

    @Override
    public String getId() {
        return bookingId;
    }

    public Guest getGuest() {
        return guest;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getPricingPolicy() {
        return pricingPolicy;
    }

    /**
     * @return an unmodifiable view of the payments; {@link #addPayment(Payment)} is the
     *         only way to change the list, so the aggregate cannot be corrupted from outside.
     */
    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    /**
     * @return the number of nights of this stay.
     */
    public int nights() {
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    /**
     * @return {@code true} when this booking's date range intersects {@code [from, to)}
     *         while still holding the room.
     */
    public boolean overlaps(LocalDate from, LocalDate to) {
        return holdsRoom() && checkIn.isBefore(to) && from.isBefore(checkOut);
    }

    /**
     * @return {@code true} while the room is still blocked by this booking.
     */
    public boolean holdsRoom() {
        return status.holdsRoom();
    }

    // ------------------------------------------------------------------ Payable

    @Override
    public double totalAmount() {
        return status == BookingStatus.CANCELLED ? cancellationCharge : quotedTotal;
    }

    @Override
    public double amountPaid() {
        double paid = 0;
        for (Payment payment : payments) {
            paid += payment.getAmount();
        }
        return Money.round(paid);
    }

    @Override
    public double balance() {
        double outstanding = totalAmount() - amountPaid();
        return outstanding < 0 ? 0 : Money.round(outstanding);
    }

    @Override
    public boolean isSettled() {
        return balance() <= EPSILON;
    }

    // ------------------------------------------------------- life cycle control

    /**
     * Registers the arrival of the guest.
     *
     * @throws IllegalStateException when the booking is not in the {@code RESERVED} state
     */
    public void checkIn() {
        if (status != BookingStatus.RESERVED) {
            throw new IllegalStateException(
                    "booking " + bookingId + " is " + status + " and cannot be checked in");
        }
        status = BookingStatus.CHECKED_IN;
        room.setStatus(RoomStatus.OCCUPIED);
    }

    /**
     * Closes the stay and frees the room.
     *
     * @throws IllegalStateException when the booking has not been checked in, or the bill
     *                               has not been settled
     */
    public void checkOut() {
        if (status != BookingStatus.CHECKED_IN) {
            throw new IllegalStateException(
                    "booking " + bookingId + " is " + status + " and cannot be checked out");
        }
        if (!isSettled()) {
            throw new IllegalStateException(
                    "booking " + bookingId + " still has an outstanding balance of "
                            + Money.format(balance()));
        }
        status = BookingStatus.CHECKED_OUT;
        room.setStatus(RoomStatus.AVAILABLE);
    }

    /**
     * Fee owed when the reservation is cancelled on {@code today}.
     *
     * @param today the business date the cancellation is requested on
     * @return zero when the arrival is at least {@value #FREE_CANCELLATION_DAYS} days away,
     *         otherwise one night at the room's current rate
     */
    public double cancellationFee(LocalDate today) {
        Objects.requireNonNull(today, "today");
        long daysUntilArrival = ChronoUnit.DAYS.between(today, checkIn);
        if (daysUntilArrival >= FREE_CANCELLATION_DAYS) {
            return 0.0;
        }
        return Money.round(room.nightlyRate());
    }

    /**
     * Cancels a reservation that has not started yet and applies the cancellation policy.
     *
     * @param today the business date the cancellation is requested on
     * @throws IllegalStateException when the booking is already checked in or finished
     */
    public void cancel(LocalDate today) {
        if (status != BookingStatus.RESERVED) {
            throw new IllegalStateException(
                    "booking " + bookingId + " is " + status + " and cannot be cancelled");
        }
        status = BookingStatus.CANCELLED;
        cancellationCharge = cancellationFee(today);
    }

    /**
     * @return the price that was quoted when the reservation was made, regardless of the
     *         booking's current status.
     */
    public double getQuotedTotal() {
        return quotedTotal;
    }

    /**
     * @return the late-cancellation fee that was charged, or zero.
     */
    public double getCancellationCharge() {
        return cancellationCharge;
    }

    /**
     * Records a received payment against this booking.
     *
     * @param payment the payment to attach; it must reference this booking
     * @throws IllegalArgumentException when the payment belongs to another booking or the
     *                                  amount is larger than the outstanding balance
     * @throws IllegalStateException    when the booking has been cancelled
     */
    public void addPayment(Payment payment) {
        Objects.requireNonNull(payment, "payment");
        if (!bookingId.equals(payment.getBookingId())) {
            throw new IllegalArgumentException(
                    "payment " + payment.getId() + " does not belong to booking " + bookingId);
        }
        if (status == BookingStatus.CANCELLED) {
            throw new IllegalStateException("a cancelled booking cannot receive payments");
        }
        if (payment.getAmount() > balance() + EPSILON) {
            throw new IllegalArgumentException(
                    "payment of " + Money.format(payment.getAmount())
                            + " exceeds the outstanding balance of " + Money.format(balance()));
        }
        payments.add(payment);
    }

    /**
     * Persistence hook that re-attaches a payment which was already validated when it was
     * first recorded. Application code must use {@link #addPayment(Payment)}.
     *
     * @param payment a payment that belongs to this booking
     */
    public void restorePayment(Payment payment) {
        Objects.requireNonNull(payment, "payment");
        if (!bookingId.equals(payment.getBookingId())) {
            throw new IllegalArgumentException(
                    "payment " + payment.getId() + " does not belong to booking " + bookingId);
        }
        payments.add(payment);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Booking)) {
            return false;
        }
        return bookingId.equals(((Booking) other).bookingId);
    }

    @Override
    public int hashCode() {
        return bookingId.hashCode();
    }

    @Override
    public String toString() {
        return String.format("%s | %s | room %s | %s to %s (%d night(s)) | total %s | paid %s | %s",
                bookingId, guest.getName(), room.getRoomNumber(), checkIn, checkOut, nights(),
                Money.format(quotedTotal), Money.format(amountPaid()), status);
    }
}
