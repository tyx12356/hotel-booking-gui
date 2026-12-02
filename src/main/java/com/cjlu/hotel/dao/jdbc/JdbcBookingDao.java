package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.BookingDao;
import com.cjlu.hotel.dao.PaymentDao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Derby-backed {@link BookingDao}.
 *
 * <p>A booking row stores only the identifiers of its guest and its room, so every query
 * here is a three-table join that rebuilds the complete aggregate. That is deliberately the
 * DAO's job: the service layer must never be able to see a booking that is missing its
 * guest, and the foreign keys in the schema guarantee a booking cannot exist without one.</p>
 *
 * <p>Payments are fetched with <em>one</em> extra query and then grouped by booking id,
 * rather than one query per booking. That keeps a booking list of any size at two round
 * trips while still returning every booking with its payment history attached - a caller
 * that receives a {@link Booking} from this DAO never has to remember to load the payments
 * itself.</p>
 */
public final class JdbcBookingDao extends AbstractJdbcDao<Booking> implements BookingDao {

    private static final String SELECT = """
            SELECT b.id                AS b_id,
                   b.check_in,
                   b.check_out,
                   b.created_at,
                   b.status            AS b_status,
                   b.quoted_total,
                   b.pricing_policy,
                   b.cancellation_charge,
                   g.id                AS g_id,
                   g.full_name         AS g_name,
                   g.phone             AS g_phone,
                   g.id_number         AS g_id_number,
                   g.email             AS g_email,
                   r.room_number       AS r_number,
                   r.floor_no          AS r_floor,
                   r.room_class        AS r_class,
                   r.room_status       AS r_status
              FROM bookings b
              JOIN guests g ON g.id = b.guest_id
              JOIN rooms  r ON r.room_number = b.room_number""";

    private static final String ORDER = " ORDER BY b.check_in DESC, b.id DESC";

    private static final String UPDATE = "UPDATE bookings SET guest_id = ?, room_number = ?,"
            + " check_in = ?, check_out = ?, created_at = ?, status = ?, quoted_total = ?,"
            + " pricing_policy = ?, cancellation_charge = ? WHERE id = ?";

    private static final String INSERT = "INSERT INTO bookings (guest_id, room_number, check_in,"
            + " check_out, created_at, status, quoted_total, pricing_policy, cancellation_charge, id)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final PaymentDao payments;

    public JdbcBookingDao(ConnectionSource connections, PaymentDao payments) {
        super(connections);
        this.payments = payments;
    }

    @Override
    public void save(Booking booking) {
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            bind(update, booking);
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("save booking " + booking.getId(), failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            bind(insert, booking);
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("save booking " + booking.getId(), failure);
        }
    }

    private static void bind(PreparedStatement statement, Booking booking) throws SQLException {
        statement.setString(1, booking.getGuest().getId());
        statement.setString(2, booking.getRoom().getRoomNumber());
        statement.setDate(3, Date.valueOf(booking.getCheckIn()));
        statement.setDate(4, Date.valueOf(booking.getCheckOut()));
        statement.setTimestamp(5, Timestamp.valueOf(booking.getCreatedAt()));
        statement.setString(6, booking.getStatus().name());
        statement.setBigDecimal(7, BigDecimal.valueOf(booking.getQuotedTotal()));
        statement.setString(8, booking.getPricingPolicy());
        statement.setBigDecimal(9, BigDecimal.valueOf(booking.getCancellationCharge()));
        statement.setString(10, booking.getId());
    }

    @Override
    public Optional<Booking> findById(String id) {
        return findByBookingId(id);
    }

    @Override
    public Optional<Booking> findByBookingId(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) {
            return Optional.empty();
        }
        try (PreparedStatement statement = connection().prepareStatement(
                SELECT + " WHERE b.id = ?")) {
            statement.setString(1, bookingId.trim().toUpperCase(Locale.ROOT));
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                Booking booking = map(rows);
                for (Payment payment : payments.findByBookingId(booking.getId())) {
                    booking.restorePayment(payment);
                }
                return Optional.of(booking);
            }
        } catch (SQLException failure) {
            throw translate("look up booking " + bookingId, failure);
        }
    }

    @Override
    public List<Booking> findAll() {
        return query(SELECT + ORDER, null);
    }

    @Override
    public List<Booking> findByStatus(BookingStatus status) {
        if (status == null) {
            return findAll();
        }
        return query(SELECT + " WHERE b.status = ?" + ORDER, status.name());
    }

    @Override
    public List<Booking> findByGuestId(String guestId) {
        if (guestId == null || guestId.isBlank()) {
            return List.of();
        }
        return query(SELECT + " WHERE b.guest_id = ?" + ORDER,
                guestId.trim().toUpperCase(Locale.ROOT));
    }

    @Override
    public List<Booking> findByRoomNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            return List.of();
        }
        return query(SELECT + " WHERE b.room_number = ?" + ORDER, roomNumber.trim());
    }

    private List<Booking> query(String sql, String parameter) {
        List<Booking> bookings = new ArrayList<>();
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            if (parameter != null) {
                statement.setString(1, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    bookings.add(map(rows));
                }
            }
        } catch (SQLException failure) {
            throw translate("read the booking list", failure);
        }
        attachPayments(bookings);
        return bookings;
    }

    /**
     * Attaches the whole payment ledger to the bookings in two queries (one for the
     * bookings, one for all payments) instead of one query per booking.
     */
    private void attachPayments(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return;
        }
        Map<String, List<Payment>> byBooking = new HashMap<>();
        for (Payment payment : payments.findAll()) {
            byBooking.computeIfAbsent(payment.getBookingId(), key -> new ArrayList<>())
                    .add(payment);
        }
        for (Booking booking : bookings) {
            for (Payment payment : byBooking.getOrDefault(booking.getId(), List.of())) {
                booking.restorePayment(payment);
            }
        }
    }

    private static Booking map(ResultSet rows) throws SQLException {
        Guest guest = new Guest(
                rows.getString("g_id"),
                rows.getString("g_name"),
                rows.getString("g_phone"),
                rows.getString("g_id_number"),
                rows.getString("g_email"));
        Room room = Room.create(
                RoomClass.parse(rows.getString("r_class")),
                rows.getString("r_number"),
                rows.getInt("r_floor"),
                RoomStatus.valueOf(rows.getString("r_status").trim().toUpperCase(Locale.ROOT)));
        return new Booking(
                rows.getString("b_id"),
                guest,
                room,
                rows.getDate("check_in").toLocalDate(),
                rows.getDate("check_out").toLocalDate(),
                rows.getTimestamp("created_at").toLocalDateTime(),
                rows.getBigDecimal("quoted_total").doubleValue(),
                rows.getString("pricing_policy"),
                BookingStatus.valueOf(rows.getString("b_status").trim().toUpperCase(Locale.ROOT)),
                rows.getBigDecimal("cancellation_charge").doubleValue());
    }

    @Override
    public int count() {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT COUNT(*) FROM bookings");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException failure) {
            throw translate("count the bookings", failure);
        }
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM bookings WHERE id = ?")) {
            statement.setString(1, id.trim().toUpperCase(Locale.ROOT));
            return statement.executeUpdate() > 0;
        } catch (SQLException failure) {
            throw translate("delete booking " + id, failure);
        }
    }
}
