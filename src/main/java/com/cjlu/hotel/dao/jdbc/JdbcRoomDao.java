package com.cjlu.hotel.dao.jdbc;

import com.cjlu.hotel.dao.RoomDao;
import com.cjlu.hotel.db.ConnectionSource;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Derby-backed {@link RoomDao}.
 *
 * <p>The database stores the {@link RoomClass} tag rather than a Java class name, so this
 * DAO is the <em>only</em> place that knows how a tag maps back onto
 * {@code StandardRoom} / {@code DeluxeRoom} / {@code Suite} - the mapping is delegated to
 * {@link Room#create(RoomClass, String, int, RoomStatus)}, which is the Factory Method of
 * the domain model.</p>
 */
public final class JdbcRoomDao extends AbstractJdbcDao<Room> implements RoomDao {

    private static final String COLUMNS = "room_number, floor_no, room_class, room_status";
    private static final String SELECT_ALL = "SELECT " + COLUMNS + " FROM rooms";
    private static final String UPDATE =
            "UPDATE rooms SET floor_no = ?, room_class = ?, room_status = ? WHERE room_number = ?";
    private static final String INSERT =
            "INSERT INTO rooms (floor_no, room_class, room_status, room_number) VALUES (?, ?, ?, ?)";

    public JdbcRoomDao(ConnectionSource connections) {
        super(connections);
    }

    @Override
    public void save(Room room) {
        Connection connection = connection();
        try (PreparedStatement update = connection.prepareStatement(UPDATE)) {
            bind(update, room);
            if (update.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException failure) {
            throw translate("save room " + room.getRoomNumber(), failure);
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            bind(insert, room);
            insert.executeUpdate();
        } catch (SQLException failure) {
            throw translate("save room " + room.getRoomNumber(), failure);
        }
    }

    private static void bind(PreparedStatement statement, Room room) throws SQLException {
        statement.setInt(1, room.getFloor());
        statement.setString(2, room.getRoomClass().name());
        statement.setString(3, room.getStatus().name());
        statement.setString(4, room.getRoomNumber());
    }

    @Override
    public Optional<Room> findById(String id) {
        return findByNumber(id);
    }

    @Override
    public Optional<Room> findByNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            return Optional.empty();
        }
        String sql = SELECT_ALL + " WHERE room_number = ?";
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            statement.setString(1, roomNumber.trim());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw translate("look up room " + roomNumber, failure);
        }
    }

    @Override
    public List<Room> findAll() {
        return query(SELECT_ALL + " ORDER BY room_number", null);
    }

    @Override
    public List<Room> findByClass(RoomClass roomClass) {
        if (roomClass == null) {
            return findAll();
        }
        return query(SELECT_ALL + " WHERE room_class = ? ORDER BY room_number", roomClass.name());
    }

    private List<Room> query(String sql, String parameter) {
        List<Room> rooms = new ArrayList<>();
        try (PreparedStatement statement = connection().prepareStatement(sql)) {
            if (parameter != null) {
                statement.setString(1, parameter);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    rooms.add(map(rows));
                }
            }
        } catch (SQLException failure) {
            throw translate("read the room list", failure);
        }
        return rooms;
    }

    @Override
    public Map<RoomClass, Integer> countByClass() {
        Map<RoomClass, Integer> counts = new EnumMap<>(RoomClass.class);
        for (RoomClass roomClass : RoomClass.values()) {
            counts.put(roomClass, 0);
        }
        String sql = "SELECT room_class, COUNT(*) FROM rooms GROUP BY room_class";
        try (PreparedStatement statement = connection().prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                counts.put(RoomClass.parse(rows.getString(1)), rows.getInt(2));
            }
        } catch (SQLException failure) {
            throw translate("count the rooms by class", failure);
        }
        return Collections.unmodifiableMap(counts);
    }

    private static Room map(ResultSet rows) throws SQLException {
        return Room.create(
                RoomClass.parse(rows.getString("room_class")),
                rows.getString("room_number"),
                rows.getInt("floor_no"),
                RoomStatus.valueOf(rows.getString("room_status").trim().toUpperCase(Locale.ROOT)));
    }

    @Override
    public int count() {
        try (PreparedStatement statement = connection().prepareStatement(
                "SELECT COUNT(*) FROM rooms");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        } catch (SQLException failure) {
            throw translate("count the rooms", failure);
        }
    }

    @Override
    public boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try (PreparedStatement statement = connection().prepareStatement(
                "DELETE FROM rooms WHERE room_number = ?")) {
            statement.setString(1, id.trim());
            return statement.executeUpdate() > 0;
        } catch (SQLException failure) {
            throw translate("delete room " + id, failure);
        }
    }
}
