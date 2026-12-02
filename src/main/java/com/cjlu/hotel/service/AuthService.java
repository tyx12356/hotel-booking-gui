package com.cjlu.hotel.service;

import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.model.Staff;
import com.cjlu.hotel.dao.StaffDao;

/**
 * Front-desk authentication (functional requirement FR-10).
 *
 * <p>Authentication lives in its own service rather than inside the login screen so that
 * the same rule can later be reused by a GUI without copying the logic.</p>
 */
public class AuthService {

    private final StaffDao staff;

    public AuthService(StaffDao staff) {
        this.staff = staff;
    }

    /**
     * Verifies a login attempt.
     *
     * @param username the login name, case insensitive
     * @param password the password
     * @return the authenticated member of staff, whose role then decides which menu
     *         entries the console offers
     * @throws ValidationException when the credentials are blank or wrong
     */
    public Staff login(String username, String password) throws HotelException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ValidationException("Both the user name and the password are required.");
        }
        Staff account = staff.findByUsername(username)
                .orElseThrow(() -> new ValidationException(
                        "Unknown user name \"" + username.trim() + "\"."));
        if (!account.authenticate(password)) {
            throw new ValidationException("Incorrect password for user \"" + account.getUsername() + "\".");
        }
        return account;
    }

    /**
     * @return the staff accounts that exist, used by the login screen to print a hint.
     */
    public String describeAvailableAccounts() {
        StringBuilder description = new StringBuilder();
        for (Staff account : staff.findAll()) {
            if (description.length() > 0) {
                description.append(System.lineSeparator()).append("  ");
            }
            description.append(String.format("%-12s %-13s (%s)",
                    account.getUsername(), account.getRole(), account.getName()));
        }
        return description.toString();
    }
}
