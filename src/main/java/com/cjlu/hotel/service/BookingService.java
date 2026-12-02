package com.cjlu.hotel.service;

import com.cjlu.hotel.exception.EntityNotFoundException;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.exception.InvalidStateException;
import com.cjlu.hotel.exception.RoomNotAvailableException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.dao.BookingDao;
import com.cjlu.hotel.dao.PaymentDao;
import com.cjlu.hotel.util.IdGenerator;
import com.cjlu.hotel.util.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The front-desk workhorse: reservations, arrivals, departures, cancellations and
 * payments (functional requirements FR-4 to FR-9 and FR-13).
 *
 * <p>This class is the single place where a booking may change. Every operation follows
 * the same shape: validate the request, ask the model to perform the transition, then
 * write the affected files. Because the transitions themselves are enforced inside
 * {@link Booking}, the service cannot accidentally skip a rule even if a new caller is
 * added later.</p>
 */
public class BookingService {

    /** A single reservation may not exceed this many nights. */
    public static final int MAX_NIGHTS = 30;

    private final BookingDao bookings;
    private final PaymentDao payments;
    private final GuestService guestService;
    private final RoomService roomService;
    private final PricingService pricingService;

    private final IdGenerator bookingIds = new IdGenerator("BK");
    private final IdGenerator paymentIds = new IdGenerator("PM");
    private final Supplier<LocalDateTime> clock;

    public BookingService(BookingDao bookings, PaymentDao payments,
                          GuestService guestService, RoomService roomService,
                          PricingService pricingService) {
        this(bookings, payments, guestService, roomService, pricingService, LocalDateTime::now);
    }

    /**
     * Constructor used by tests and by the demonstration mode to control the clock.
     *
     * @param clock supplies "now" for every timestamp the service records
     */
    public BookingService(BookingDao bookings, PaymentDao payments,
                          GuestService guestService, RoomService roomService,
                          PricingService pricingService, Supplier<LocalDateTime> clock) {
        this.bookings = bookings;
        this.payments = payments;
        this.guestService = guestService;
        this.roomService = roomService;
        this.pricingService = pricingService;
        this.clock = clock;
        bookingIds.seedFrom(bookings.findAll().stream().map(Booking::getId).collect(Collectors.toList()));
        paymentIds.seedFrom(payments.findAll().stream().map(Payment::getId).collect(Collectors.toList()));
    }

    /**
     * @return the current timestamp with the nanosecond part removed, so that the stored
     *         timestamps stay readable and comparing two of them is meaningful.
     */
    private LocalDateTime now() {
        return clock.get().truncatedTo(ChronoUnit.SECONDS);
    }

    // ------------------------------------------------------------------ FR-4

    /**
     * Creates a reservation.
     *
     * @param guestId             the guest who is booking
     * @param roomClass           the class of room requested
     * @param preferredRoomNumber a specific room, or {@code null} to let the system pick
     * @param checkIn             first night of the stay
     * @param checkOut            departure morning
     * @return the new booking
     * @throws ValidationException        when a value breaks a rule
     * @throws RoomNotAvailableException  when no suitable room is free
     * @throws EntityNotFoundException    when the guest does not exist
     * @throws HotelException             when the booking could not be saved
     */
    public Booking create(String guestId, RoomClass roomClass, String preferredRoomNumber,
                          LocalDate checkIn, LocalDate checkOut) throws HotelException {
        if (roomClass == null) {
            throw new ValidationException("Please choose a room class.");
        }
        if (checkIn == null || checkOut == null) {
            throw new ValidationException("Both the arrival and the departure date are required.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ValidationException("The departure date must be after the arrival date.");
        }
        if (checkIn.isBefore(today())) {
            throw new ValidationException("The arrival date cannot be in the past.");
        }
        int nights = (int) ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > MAX_NIGHTS) {
            throw new ValidationException("A single reservation may not exceed "
                    + MAX_NIGHTS + " nights (requested " + nights + ").");
        }

        Guest guest = guestService.require(guestId);
        Room room = selectRoom(roomClass, preferredRoomNumber, checkIn, checkOut);
        double total = pricingService.quote(room, checkIn, checkOut);

        Booking booking = new Booking(bookingIds.next(), guest, room, checkIn, checkOut,
                now(), total, pricingService.describeCurrentPolicy());
        bookings.save(booking);
        return booking;
    }

    private Room selectRoom(RoomClass roomClass, String preferredRoomNumber,
                            LocalDate checkIn, LocalDate checkOut)
            throws HotelException {
        if (preferredRoomNumber != null && !preferredRoomNumber.isBlank()) {
            Room room = roomService.require(preferredRoomNumber);
            if (room.getRoomClass() != roomClass) {
                throw new ValidationException(String.format(
                        "Room %s is a %s room, not a %s room.",
                        room.getRoomNumber(), room.getRoomClass(), roomClass));
            }
            if (!roomService.isBookable(room, checkIn, checkOut)) {
                throw new RoomNotAvailableException(String.format(
                        "Room %s is not available from %s to %s.", room.getRoomNumber(),
                        checkIn, checkOut));
            }
            return room;
        }
        List<Room> candidates = roomService.bookableRooms(roomClass, checkIn, checkOut);
        if (candidates.isEmpty()) {
            throw new RoomNotAvailableException(String.format(
                    "No %s room is available from %s to %s.", roomClass, checkIn, checkOut));
        }
        return candidates.get(0);
    }

    // ------------------------------------------------------------------ FR-5

    /**
     * Checks a guest in.
     *
     * @throws InvalidStateException when the booking is not awaiting arrival
     */
    public Booking checkIn(String bookingId) throws HotelException {
        Booking booking = require(bookingId);
        try {
            booking.checkIn();
        } catch (IllegalStateException invalid) {
            throw new InvalidStateException(invalid.getMessage());
        }
        bookings.save(booking);
        roomService.save(booking.getRoom());
        return booking;
    }

    // ------------------------------------------------------------------ FR-6

    /**
     * Checks a guest out. The bill must be settled first.
     *
     * @throws InvalidStateException when the booking has not been checked in, or money is
     *                               still outstanding
     */
    public Booking checkOut(String bookingId) throws HotelException {
        Booking booking = require(bookingId);
        try {
            booking.checkOut();
        } catch (IllegalStateException invalid) {
            throw new InvalidStateException(invalid.getMessage());
        }
        bookings.save(booking);
        roomService.save(booking.getRoom());
        return booking;
    }

    // ------------------------------------------------------------------ FR-8

    /**
     * Cancels a reservation and applies the cancellation policy.
     *
     * @return the cancelled booking; {@link Booking#getCancellationCharge()} tells whether a
     *         late-cancellation fee was raised
     * @throws InvalidStateException when the booking has already started or finished
     */
    public Booking cancel(String bookingId) throws HotelException {
        Booking booking = require(bookingId);
        try {
            booking.cancel(today());
        } catch (IllegalStateException invalid) {
            throw new InvalidStateException(invalid.getMessage());
        }
        bookings.save(booking);
        return booking;
    }

    // ------------------------------------------------------------------ FR-7

    /**
     * Records a payment against a booking.
     *
     * @param bookingId the booking being paid
     * @param amount    the amount received, greater than zero and not more than the balance
     * @param method    how the guest paid
     * @throws ValidationException    when the amount is out of range
     * @throws InvalidStateException  when the booking was cancelled
     */
    public Payment recordPayment(String bookingId, double amount, PaymentMethod method)
            throws HotelException {
        Booking booking = require(bookingId);
        if (method == null) {
            throw new ValidationException("Please choose a payment method.");
        }
        if (amount <= 0) {
            throw new ValidationException("The payment amount must be greater than zero.");
        }
        if (amount > booking.balance() + 0.005) {
            throw new ValidationException("The outstanding balance is only "
                    + Money.format(booking.balance()) + "; please enter a smaller amount.");
        }
        Payment payment = new Payment(paymentIds.next(), booking.getId(), amount, method, now());
        try {
            booking.addPayment(payment);
        } catch (IllegalArgumentException | IllegalStateException rejected) {
            throw new ValidationException(rejected.getMessage(), rejected);
        }
        payments.save(payment);
        bookings.save(booking);
        return payment;
    }

    // ------------------------------------------------------------------ queries

    /**
     * @param bookingId a booking identifier
     * @return the booking
     * @throws EntityNotFoundException when no such booking exists
     */
    public Booking require(String bookingId) throws HotelException {
        if (bookingId == null || bookingId.isBlank()) {
            throw new ValidationException("A booking reference is required.");
        }
        return bookings.findByBookingId(bookingId).orElseThrow(() ->
                EntityNotFoundException.of("booking", bookingId.trim()));
    }

    /**
     * @return every booking, most recent arrival first
     */
    public List<Booking> all() {
        return bookings.findAll().stream()
                .sorted((left, right) -> right.getCheckIn().compareTo(left.getCheckIn()))
                .collect(Collectors.toList());
    }

    /**
     * @param status the status to filter on
     * @return the bookings in that status
     */
    public List<Booking> byStatus(BookingStatus status) {
        return bookings.findByStatus(status);
    }

    /**
     * @param guestId a guest identifier
     * @return that guest's booking history, most recent arrival first
     */
    public List<Booking> byGuest(String guestId) {
        return guestService.findById(guestId)
                .map(guest -> bookings.findByGuestId(guest.getId()))
                .orElse(List.of());
    }

    /**
     * @return money that is still owed to the hotel across all bookings.
     */
    public double outstandingBalance() {
        double outstanding = 0;
        for (Booking booking : bookings.findAll()) {
            outstanding += booking.balance();
        }
        return Money.round(outstanding);
    }

    /**
     * @return every payment received so far.
     */
    public List<Payment> allPayments() {
        return payments.findAll();
    }

    /**
     * @return the business date used for cancellation policy decisions.
     */
    public LocalDate today() {
        return now().toLocalDate();
    }
}
