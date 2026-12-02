package com.cjlu.hotel.dao;

import com.cjlu.hotel.dao.jdbc.JdbcBookingDao;
import com.cjlu.hotel.dao.jdbc.JdbcGuestDao;
import com.cjlu.hotel.dao.jdbc.JdbcPaymentDao;
import com.cjlu.hotel.dao.jdbc.JdbcRoomDao;
import com.cjlu.hotel.dao.jdbc.JdbcSettingsDao;
import com.cjlu.hotel.dao.jdbc.JdbcStaffDao;
import com.cjlu.hotel.db.ConnectionSource;

import java.util.Objects;

/**
 * Creates the data-access objects and hands them out as their interfaces.
 *
 * <p>This is the <b>Factory</b> of the persistence layer. Its value is not the object
 * creation itself but the two things it guarantees:</p>
 * <ul>
 *   <li>the services are written against {@code GuestDao} / {@code RoomDao} / ... and can
 *       never instantiate a concrete JDBC class, so swapping Derby for another engine is a
 *       change to this one class;</li>
 *   <li>all DAOs share the same {@link ConnectionSource}, so there is exactly one
 *       connection to the embedded database and no code path can accidentally open a
 *       second one.</li>
 * </ul>
 */
public final class DaoFactory {

    private final StaffDao staff;
    private final RoomDao rooms;
    private final GuestDao guests;
    private final BookingDao bookings;
    private final PaymentDao payments;
    private final SettingsDao settings;

    public DaoFactory(ConnectionSource connections) {
        Objects.requireNonNull(connections, "connections");
        this.staff = new JdbcStaffDao(connections);
        this.rooms = new JdbcRoomDao(connections);
        this.guests = new JdbcGuestDao(connections);
        // the booking DAO rebuilds the aggregate and therefore needs the payment ledger
        this.payments = new JdbcPaymentDao(connections);
        this.bookings = new JdbcBookingDao(connections, payments);
        this.settings = new JdbcSettingsDao(connections);
    }

    public StaffDao staff() {
        return staff;
    }

    public RoomDao rooms() {
        return rooms;
    }

    public GuestDao guests() {
        return guests;
    }

    public BookingDao bookings() {
        return bookings;
    }

    public PaymentDao payments() {
        return payments;
    }

    public SettingsDao settings() {
        return settings;
    }
}
