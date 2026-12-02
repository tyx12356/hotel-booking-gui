package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.StaffDao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.exception.PersistenceException;
import com.cjlu.hotel.model.Manager;
import com.cjlu.hotel.model.Receptionist;
import com.cjlu.hotel.model.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Derby-backed {@link StaffDao}.
 *
 * <p>The table stores a role name, and this DAO is the only class that turns that name into
 * a {@link Receptionist} or a {@link Manager}. Everything above the data-access layer keeps
 * working with a {@link Staff} reference and asks it about its permissions, so adding a new
 * role would not change a single GUI class.</p>
 */
public final class JdbcStaffDao extends AbstractJdbcDao<Staff> implements StaffDao {

    private static final String COLUMNS = "id, full_name, phone, username, password, role_name";
    private static final String SELECT_ALL = "SELECT " + COLUMNS + " FROM staff";
    private static final String UPDATE = "UPDATE staff SET full_name = ?, phone = ?, username = ?,"
            + " password = ?, role_name = ? WHERE id = ?";
    private static final String INSERT = "INSERT INTO staff"
            + " (full_name, phone, username, password, role_name, id) VALUES (?, ?, ?, ?, ?, ?)";

    public JdbcStaffDao(ConnectionSource connections) {
        super(connections);
    }

    @Override
    public void save(Staff staff) {
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            bind(update, staff);
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("save staff account " + staff.getId(), failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            bind(insert, staff);
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("save staff account " + staff.getId(), failure);
        }
    }

    private static void bind(PreparedStatement statement, Staff staff) throws SQLException {
        statement.setString(1, staff.getName());
        statement.setString(2, staff.getPhone());
        statement.setString(3, staff.getUsername());
        statement.setString(4, staff.getStoredPassword());
        statement.setString(5, staff.getRole());
        statement.setString(6, staff.getId());
    }

    @Override
    public Optional<Staff> findById(String id) {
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
            throw translate("look up staff account " + id, failure);
        }
    }

    @Override
    public Optional<Staff> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String sql = SELECT_ALL + " WHERE LOWER(username) = ?";
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            statement.setString(1, username.trim().toLowerCase(Locale.ROOT));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw translate("look up the account of " + username, failure);
        }
    }

    @Override
    public List<Staff> findAll() {
        List<Staff> staff = new ArrayList<>();
        try (PreparedStatement statement = connection().prepareStatement(
                SELECT_ALL + " ORDER BY id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                staff.add(map(rows));
            }
        } catch (SQLException failure) {
            throw translate("read the staff accounts", failure);
        }
        return staff;
    }

    private static Staff map(ResultSet rows) throws SQLException {
        String id = rows.getString("id");
        String name = rows.getString("full_name");
        String phone = rows.getString("phone");
        String username = rows.getString("username");
        String password = rows.getString("password");
        String role = rows.getString("role_name");
        if ("Manager".equalsIgnoreCase(role)) {
            return new Manager(id, name, phone, username, password);
        }
        if ("Receptionist".equalsIgnoreCase(role)) {
            return new Receptionist(id, name, phone, username, password);
        }
        throw new PersistenceException("Row " + id + " has an unknown staff role \"" + role + "\".");
    }

    @Override
    public int count() {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT COUNT(*) FROM staff");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException failure) {
            throw translate("count the staff accounts", failure);
        }
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM staff WHERE id = ?")) {
            statement.setString(1, id.trim().toUpperCase(Locale.ROOT));
            return statement.executeUpdate() > 0;
        } catch (SQLException failure) {
            throw translate("delete staff account " + id, failure);
        }
    }
}
