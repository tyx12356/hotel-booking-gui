package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.GuestDao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.model.Guest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Derby-backed {@link GuestDao}.
 *
 * <p>{@link #save(Object)} issues an {@code UPDATE} first and only inserts when no row
 * matched, which keeps one code path for "new guest" and "edited guest" without relying on
 * Derby-specific {@code MERGE} syntax.</p>
 */
public final class JdbcGuestDao extends AbstractJdbcDao<Guest> implements GuestDao {

    private static final String COLUMNS = "id, full_name, phone, id_number, email";
    private static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM guests";
    private static final String UPDATE =
            "UPDATE guests SET full_name = ?, phone = ?, id_number = ?, email = ? WHERE id = ?";
    private static final String INSERT =
            "INSERT INTO guests (full_name, phone, id_number, email, id) VALUES (?, ?, ?, ?, ?)";

    public JdbcGuestDao(ConnectionSource connections) {
        super(connections);
    }

    @Override
    public void save(Guest guest) {
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            bind(update, guest);
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("save guest " + guest.getId(), failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            bind(insert, guest);
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("save guest " + guest.getId(), failure);
        }
    }

    private static void bind(PreparedStatement statement, Guest guest) throws SQLException {
        statement.setString(1, guest.getName());
        statement.setString(2, guest.getPhone());
        statement.setString(3, guest.getIdNumber());
        statement.setString(4, guest.getEmail());
        statement.setString(5, guest.getId());
    }

    @Override
    public Optional<Guest> findById(String id) {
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
            throw translate("look up guest " + id, failure);
        }
    }

    @Override
    public Optional<Guest> findByIdNumber(String idNumber) {
        if (idNumber == null || idNumber.isBlank()) {
            return Optional.empty();
        }
        String sql = SELECT_ALL + " WHERE UPPER(id_number) = ?";
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            statement.setString(1, idNumber.trim().toUpperCase(Locale.ROOT));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw translate("look up guest document " + idNumber, failure);
        }
    }

    @Override
    public List<Guest> findAll() {
        String sql = SELECT_ALL + " ORDER BY id";
        return query(sql, null);
    }

    @Override
    public List<Guest> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String sql = SELECT_ALL
                + " WHERE LOWER(full_name) LIKE ? OR phone LIKE ? OR LOWER(id) LIKE ?"
                + " ORDER BY full_name";
        return query(sql, "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%");
    }

    private List<Guest> query(String sql, String parameter) {
        List<Guest> guests = new ArrayList<>();
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            if (parameter != null) {
                statement.setString(1, parameter);
                statement.setString(2, parameter);
                statement.setString(3, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    guests.add(map(rows));
                }
            }
        } catch (SQLException failure) {
            throw translate("read the guest list", failure);
        }
        return guests;
    }

    private static Guest map(ResultSet rows) throws SQLException {
        return new Guest(
                rows.getString("id"),
                rows.getString("full_name"),
                rows.getString("phone"),
                rows.getString("id_number"),
                rows.getString("email"));
    }

    @Override
    public int count() {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT COUNT(*) FROM guests");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException failure) {
            throw translate("count the guests", failure);
        }
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM guests WHERE id = ?")) {
            statement.setString(1, id.trim().toUpperCase(Locale.ROOT));
            return statement.executeUpdate() > 0;
        } catch (SQLException failure) {
            throw translate("delete guest " + id, failure);
        }
    }
}
