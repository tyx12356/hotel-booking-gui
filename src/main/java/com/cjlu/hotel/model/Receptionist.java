package com.cjlu.hotel.model;

/**
 * Front-desk role: handles guests, bookings and payments but has no access to
 * rate settings or management reports.
 */
public class Receptionist extends Staff {

    public Receptionist(String id, String name, String phone, String username, String password) {
        super(id, name, phone, username, password);
    }

    @Override
    public String getRole() {
        return "Receptionist";
    }

    @Override
    public boolean canManageRoomRates() {
        return false;
    }

    @Override
    public boolean canViewReports() {
        return false;
    }
}
