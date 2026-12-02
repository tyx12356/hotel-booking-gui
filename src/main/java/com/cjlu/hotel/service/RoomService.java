package com.cjlu.hotel.service;

import com.cjlu.hotel.exception.EntityNotFoundException;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.exception.InvalidStateException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;
import com.cjlu.hotel.dao.BookingDao;
import com.cjlu.hotel.dao.RoomDao;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Room inventory and availability (functional requirement FR-3).
 *
 * <p>"Available" is not a property of a room on its own: a room is bookable for a period
 * only when it is not out of service <em>and</em> no booking still holds it for an
 * overlapping period. That question needs both repositories, which is why it lives in a
 * service rather than in either repository.</p>
 */
public class RoomService {

    private final RoomDao rooms;
    private final BookingDao bookings;

    public RoomService(RoomDao rooms, BookingDao bookings) {
        this.rooms = rooms;
        this.bookings = bookings;
    }

    /**
     * @return every room, ordered by room number (the front-desk room list).
     */
    public List<Room> all() {
        return rooms.findAll().stream()
                .sorted((left, right) -> left.getRoomNumber().compareTo(right.getRoomNumber()))
                .collect(Collectors.toList());
    }

    /**
     * @return every room ordered by price, produced through {@link Room#compareTo(Room)}
     *         so that the ordering rule lives with the model rather than in the console.
     */
    public List<Room> priceList() {
        List<Room> sorted = rooms.findAll();
        Collections.sort(sorted);
        return sorted;
    }

    /**
     * @return the number of rooms of each class, for the inventory overview.
     */
    public Map<RoomClass, Integer> inventory() {
        return rooms.countByClass();
    }

    /**
     * @param roomNumber a three digit room number
     * @return the room
     * @throws EntityNotFoundException when no room has that number
     */
    public Room require(String roomNumber) throws HotelException {
        return rooms.findByNumber(roomNumber).orElseThrow(() ->
                EntityNotFoundException.of("room", roomNumber == null ? "" : roomNumber.trim()));
    }

    /**
     * Lists the rooms that can be sold for a period.
     *
     * @param roomClass the required class, or {@code null} for any class
     * @param from      first night
     * @param to        departure morning, exclusive
     * @return the bookable rooms, ordered by room number
     */
    public List<Room> bookableRooms(RoomClass roomClass, LocalDate from, LocalDate to) {
        return rooms.findAll().stream()
                .filter(room -> roomClass == null || room.getRoomClass() == roomClass)
                .filter(room -> isBookable(room, from, to))
                .sorted((left, right) -> left.getRoomNumber().compareTo(right.getRoomNumber()))
                .collect(Collectors.toList());
    }

    /**
     * @return {@code true} when the room is not out of service and no active booking
     *         overlaps the requested period.
     */
    public boolean isBookable(Room room, LocalDate from, LocalDate to) {
        if (room.getStatus() == RoomStatus.OUT_OF_SERVICE) {
            return false;
        }
        for (Booking booking : bookings.findByRoomNumber(room.getRoomNumber())) {
            if (booking.overlaps(from, to)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the total number of sellable rooms in the hotel.
     */
    public int totalRooms() {
        return rooms.count();
    }

    /**
     * Takes a room out of service, e.g. for maintenance.
     *
     * @throws InvalidStateException when the room is currently occupied.
     */
    public void takeOutOfService(Room room) throws HotelException {
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new InvalidStateException("Room " + room.getRoomNumber()
                    + " is occupied; check the guest out before taking it out of service.");
        }
        room.setStatus(RoomStatus.OUT_OF_SERVICE);
        rooms.save(room);
    }

    /**
     * Returns a room to the sellable pool.
     */
    public void returnToService(Room room) throws HotelException {
        room.setStatus(RoomStatus.AVAILABLE);
        rooms.save(room);
    }

    /**
     * Writes the current state of one room.
     *
     * <p>Called by {@link BookingService} after a check-in or a check-out, because those
     * transitions change the room's status (occupied / available) as well as the booking's.
     * Without this the room table would still say "available" after a restart even though a
     * guest is in the room - a defect that was carried in Project 1 and is fixed here.</p>
     *
     * @param room the room to store
     */
    public void save(Room room) {
        rooms.save(room);
    }
}
