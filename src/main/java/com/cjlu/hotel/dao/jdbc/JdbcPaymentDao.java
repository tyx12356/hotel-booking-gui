package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.PaymentDao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.PaymentMethod;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Derby-backed {@link PaymentDao}.
 *
 * <p>Payments live in their own table rather than inside the booking row, because a
 * booking can receive any number of partial payments. The service layer re-attaches them to
 * their booking after loading, which is why this DAO also offers a query by booking id.</p>
 */
public final class JdbcPaymentDao extends AbstractJdbcDao<Payment> implements PaymentDao {

    private static final String COLUMNS = "id, booking_id, amount, method, paid_at";
    private static final String SELECT_ALL = "SELECT " + COLUMNS + " FROM payments";
    private static final String UPDATE = "UPDATE payments SET booking_id = ?, amount = ?,"
            + " method = ?, paid_at = ? WHERE id = ?";
    private static final String INSERT = "INSERT INTO payments (booking_id, amount, method,"
            + " paid_at, id) VALUES (?, ?, ?, ?, ?)";

    public JdbcPaymentDao(ConnectionSource connections) {
        super(connections);
    }

    @Override
    public void save(Payment payment) {
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            bind(update, payment);
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("save payment " + payment.getId(), failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            bind(insert, payment);
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("save payment " + payment.getId(), failure);
        }
    }

    private static void bind(PreparedStatement statement, Payment payment) throws SQLException {
        statement.setString(1, payment.getBookingId());
        statement.setBigDecimal(2, BigDecimal.valueOf(payment.getAmount()));
        statement.setString(3, payment.getMethod().name());
        statement.setTimestamp(4, Timestamp.valueOf(payment.getPaidAt()));
        statement.setString(5, payment.getId());
    }

    @Override
    public Optional<Payment> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String sql = SELECT_ALL + " WHERE id = ?";
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            statement.setString(1, id.trim().toUpperCase(Locale.ROOT));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw translate("look up payment " + id, failure);
        }
    }

    @Override
    public List<Payment> findAll() {
        return query(SELECT_ALL + " ORDER BY paid_at, id", null);
    }

    @Override
    public List<Payment> findByBookingId(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) {
            return List.of();
        }
        return query(SELECT_ALL + " WHERE booking_id = ? ORDER BY paid_at, id",
                bookingId.trim().toUpperCase(Locale.ROOT));
    }

    private List<Payment> query(String sql, String parameter) {
        List<Payment> payments = new ArrayList<>();
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            if (parameter != null) {
                statement.setString(1, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    payments.add(map(rows));
                }
            }
        } catch (SQLException failure) {
            throw translate("read the payments", failure);
        }
        return payments;
    }

    private static Payment map(ResultSet rows) throws SQLException {
        return new Payment(
                rows.getString("id"),
                rows.getString("booking_id"),
                rows.getBigDecimal("amount").doubleValue(),
                PaymentMethod.valueOf(rows.getString("method").trim().toUpperCase(Locale.ROOT)),
                rows.getTimestamp("paid_at").toLocalDateTime());
    }

    @Override
    public int count() {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT COUNT(*) FROM payments");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException failure) {
            throw translate("count the payments", failure);
        }
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM payments WHERE id = ?")) {
            statement.setString(1, id.trim().toUpperCase(Locale.ROOT));
            return statement.executeUpdate() > 0;
        } catch (SQLException failure) {
            throw translate("delete payment " + id, failure);
        }
    }
}
