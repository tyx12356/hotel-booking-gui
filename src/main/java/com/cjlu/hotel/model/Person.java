package com.cjlu.hotel.model;

import java.util.Objects;

/**
 * Common state and behaviour shared by guests and members of staff.
 *
 * <p>Iteration 1 modelled {@code Guest} and {@code Staff} as two unrelated classes
 * whose name/phone validation was copy-pasted. Pulling the common part up into an
 * abstract base class removes the duplication and gives a single place to enforce
 * the invariants (encapsulation).</p>
 */
public abstract class Person implements Identifiable {

    private final String id;
    private String name;
    private String phone;

    /**
     * @param id    stable business identifier, never blank
     * @param name  full name, never blank
     * @param phone contact number, 7-15 digits
     * @throws IllegalArgumentException if any argument violates its invariant
     */
    protected Person(String id, String name, String phone) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("person id must not be blank");
        }
        this.id = id.trim();
        setName(name);
        setPhone(phone);
    }

    /**
     * @return the human readable role of this person, e.g. {@code "Guest"}.
     */
    public abstract String getRole();

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
    }

    public String getPhone() {
        return phone;
    }

    public final void setPhone(String phone) {
        if (phone == null || !phone.trim().matches("\\d{7,15}")) {
            throw new IllegalArgumentException("phone must contain 7 to 15 digits");
        }
        this.phone = phone.trim();
    }

    @Override
    public String toString() {
        return String.format("%s[id=%s, name=%s, phone=%s]", getRole(), id, name, phone);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        return id.equals(((Person) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
