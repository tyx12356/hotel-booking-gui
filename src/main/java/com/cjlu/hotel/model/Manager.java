package com.cjlu.hotel.model;

/**
 * Management role: adds rate management and reporting on top of the front-desk
 * duties. The extra use cases are expressed as overridden permissions, which is
 * why the use case diagram draws a generalisation from Manager to Receptionist.
 */
public class Manager extends Staff {

    public Manager(String id, String name, String phone, String username, String password) {
        super(id, name, phone, username, password);
    }

    @Override
    public String getRole() {
        return "Manager";
    }

    @Override
    public boolean canManageRoomRates() {
        return true;
    }

    @Override
    public boolean canViewReports() {
        return true;
    }
}
