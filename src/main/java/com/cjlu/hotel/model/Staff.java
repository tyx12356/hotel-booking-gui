package com.cjlu.hotel.model;

/**
 * A member of the hotel staff who can log into the front-desk system.
 *
 * <p>{@code Staff} is abstract because no one is "just staff": the console is always
 * used as a {@link Receptionist} or a {@link Manager}. The two abstract permission
 * methods are what the user interface asks about before offering a menu entry, so
 * the UI never has to test the concrete type with {@code instanceof}.</p>
 */
public abstract class Staff extends Person {

    private final String username;
    private final String password;

    protected Staff(String id, String name, String phone, String username, String password) {
        super(id, name, phone);
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username must not be blank");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("password must be at least 4 characters");
        }
        this.username = username.trim().toLowerCase();
        this.password = password;
    }

    /**
     * @return {@code true} when the supplied password matches this account.
     */
    public final boolean authenticate(String candidate) {
        return password.equals(candidate);
    }

    /**
     * @return {@code true} when this role may change room rates and seasonal surcharges.
     */
    public abstract boolean canManageRoomRates();

    /**
     * @return {@code true} when this role may view occupancy and revenue reports.
     */
    public abstract boolean canViewReports();

    public String getUsername() {
        return username;
    }

    /**
     * The stored credential, needed by the persistence layer to write the account back to
     * disk and by nothing else.
     *
     * <p>Project 1 stores the password as plain text because the system runs on a single
     * front-desk machine and no security requirement was stated. The method is deliberately
     * named after storage rather than after the secret so that a later iteration can replace
     * it with a salted hash without changing any caller except the repository.</p>
     *
     * @return the stored credential of this account
     */
    public String getStoredPassword() {
        return password;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | login %s", getId(), getName(), username);
    }
}
