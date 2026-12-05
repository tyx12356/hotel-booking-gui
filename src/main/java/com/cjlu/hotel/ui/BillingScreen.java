package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.util.Money;

import java.io.PrintStream;
import java.util.List;

/**
 * Billing screen (functional requirement FR-7).
 */
public class BillingScreen extends AbstractScreen {

    public BillingScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Payments";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Show the bill of a booking");
        out.println("   2) Record a payment");
        out.println("   3) List every payment received");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 3);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> showBill();
            case 2 -> recordPayment();
            case 3 -> listPayments();
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    private void showBill() throws HotelException {
        printSection("Bill of a booking");
        Booking booking = context.bookings().require(
                in.readText("    Booking reference: ", "Booking reference"));
        printBookingDetail(booking);
        breadcrumbPause();
    }

    private void recordPayment() throws HotelException {
        printSection("Record a payment");
        Booking booking = context.bookings().require(
                in.readText("    Booking reference: ", "Booking reference"));
        printBookingDetail(booking);
        if (booking.balance() <= 0) {
            printInfo("This booking is already fully paid.");
            breadcrumbPause();
            return;
        }
        double amount = readAmountWithinBalance(booking.balance());
        PaymentMethod method = askPaymentMethod();

        Payment payment = context.bookings().recordPayment(booking.getId(), amount, method);
        printSuccess("Payment " + payment.getId() + " of " + Money.format(payment.getAmount())
                + " recorded (" + payment.getMethod().getDisplayName() + ").");
        printMoneyLine("Outstanding balance", booking.balance());
        breadcrumbPause();
    }

    /**
     * Reads an amount that must not exceed the outstanding balance. Pressing Enter accepts
     * the whole balance, which is what the front desk does nine times out of ten.
     */
    private double readAmountWithinBalance(double balance) {
        while (true) {
            String raw = in.readOptionalText(String.format(
                    "    Amount (Enter = full balance %s): ", Money.format(balance)));
            if (raw.isEmpty()) {
                return balance;
            }
            try {
                double amount = Double.parseDouble(raw);
                if (amount <= 0) {
                    out.println("  ! The amount must be greater than zero.");
                    continue;
                }
                if (amount > balance + 0.005) {
                    out.println("  ! The outstanding balance is only "
                            + Money.format(balance) + ".");
                    continue;
                }
                return amount;
            } catch (NumberFormatException notAnAmount) {
                out.println("  ! \"" + raw + "\" is not a valid amount.");
            }
        }
    }

    private void listPayments() {
        printSection("Payments received");
        List<Payment> payments = context.bookings().allPayments();
        out.println();
        if (payments.isEmpty()) {
            printEmpty("payments");
        } else {
            out.printf("    %-8s %-9s %12s  %-16s %s%n",
                    "Payment", "Booking", "Amount", "Method", "Recorded");
            for (Payment payment : payments) {
                out.printf("    %-8s %-9s %12s  %-16s %s%n",
                        payment.getId(),
                        payment.getBookingId(),
                        Money.format(payment.getAmount()),
                        payment.getMethod().getDisplayName(),
                        payment.getPaidAt().toString().replace('T', ' '));
            }
            out.println();
            printInfo(payments.size() + " payment(s); total outstanding across all bookings: "
                    + Money.format(context.bookings().outstandingBalance()));
        }
        breadcrumbPause();
    }
}
