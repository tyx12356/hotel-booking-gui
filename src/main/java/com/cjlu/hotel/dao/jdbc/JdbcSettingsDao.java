package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.SettingsDao;
import com.cjlu.hotel.db.ConnectionSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Derby-backed {@link SettingsDao}.
 */
public final class JdbcSettingsDao extends JdbcSupport implements SettingsDao {

    private static final String SELECT =
            "SELECT setting_value FROM settings WHERE setting_name = ?";
    private static final String UPDATE =
            "UPDATE settings SET setting_value = ? WHERE setting_name = ?";
    private static final String INSERT =
            "INSERT INTO settings (setting_value, setting_name) VALUES (?, ?)";

    public JdbcSettingsDao(ConnectionSource connections) {
        super(connections);
    }

    @Override
    public Optional<String> find(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        try (PreparedStatement statement = connection().prepareStatement(SELECT)) {
            statement.setString(1, name.trim());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.ofNullable(rows.getString(1)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw translate("read the setting " + name, failure);
        }
    }

    @Override
    public void put(String name, String value) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a setting needs a name");
        }
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            update.setString(1, value);
            update.setString(2, name.trim());
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("write the setting " + name, failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, value);
            insert.setString(2, name.trim());
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("write the setting " + name, failure);
        }
    }
}
