package com.cjlu.hotel.dao;

import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data access for the room inventory.
 */
public interface RoomDao extends Dao<Room> {

    /**
     * @param roomNumber the room number
     * @return the room, if it exists
     */
    Optional<Room> findByNumber(String roomNumber);

    /**
     * @param roomClass a commercial class, or {@code null} for every room
     * @return the rooms of that class, ordered by room number
     */
    List<Room> findByClass(RoomClass roomClass);

    /**
     * Uses {@code SELECT room_class, COUNT(*)} instead of counting in Java, so that the
     * inventory summary is one round trip regardless of how many rooms exist.
     *
     * @return the number of rooms per class, with zero for classes that have none
     */
    Map<RoomClass, Integer> countByClass();
}
