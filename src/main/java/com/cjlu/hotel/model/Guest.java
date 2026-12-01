package com.cjlu.hotel.model;

/**
 * A hotel customer.
 */
public class Guest extends Person {

    /**
     * Shown in the guest list when no e-mail address was given, and written to the data
     * file. {@link #setEmail(String)} accepts it again when the file is read back, so that
     * a guest registered without an address survives the round trip to disk.
     */
    private static final String NO_EMAIL = "-";

    private final String idNumber;
    private String email;

    /**
     * Creates a guest. Use this constructor through {@code GuestService}, which is
     * responsible for allocating the guest identifier.
     */
    public Guest(String id, String name, String phone, String idNumber, String email) {
        super(id, name, phone);
        if (idNumber == null || !idNumber.trim().matches("[0-9A-Za-z]{6,20}")) {
            throw new IllegalArgumentException("id number must be 6 to 20 letters or digits");
        }
        this.idNumber = idNumber.trim().toUpperCase();
        setEmail(email);
    }

    @Override
    public String getRole() {
        return "Guest";
    }

    public String getIdNumber() {
        return idNumber;
    }

    public String getEmail() {
        return email;
    }

    /**
     * @param email an e-mail address, or blank (or the {@value #NO_EMAIL} placeholder) when
     *              the guest does not provide one
     */
    public void setEmail(String email) {
        if (email == null || email.isBlank() || NO_EMAIL.equals(email.trim())) {
            this.email = NO_EMAIL;
            return;
        }
        String candidate = email.trim();
        if (!candidate.matches("[\\w.+-]+@[\\w-]+\\.[\\w.]{2,}")) {
            throw new IllegalArgumentException("e-mail address is not valid");
        }
        this.email = candidate;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | phone %s | id %s | %s",
                getId(), getName(), getPhone(), idNumber, email);
    }
}
