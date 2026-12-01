package com.cjlu.hotel.model;

/**
 * Abstraction for anything the hotel can charge money for.
 *
 * <p>In iteration 1 the money logic lived directly inside {@code Booking} as four
 * loose {@code double} fields. Extracting {@code Payable} means any future
 * billable entity (invoices, restaurant tabs, laundry) can reuse the same money
 * contract, and the console views can print balances without knowing the concrete
 * type (polymorphism).</p>
 */
public interface Payable {

    /**
     * @return the gross amount that has to be paid, in the hotel currency.
     */
    double totalAmount();

    /**
     * @return how much money has already been received for this bill.
     */
    double amountPaid();

    /**
     * @return {@code totalAmount() - amountPaid()}; never negative.
     */
    double balance();

    /**
     * @return {@code true} when the balance has been fully settled.
     */
    boolean isSettled();
}
