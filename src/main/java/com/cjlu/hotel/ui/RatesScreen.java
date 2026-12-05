package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.SeasonalSurchargePricing;
import com.cjlu.hotel.util.Money;

import java.io.PrintStream;

/**
 * Rate settings screen (functional requirement FR-12), manager only.
 */
public class RatesScreen extends AbstractScreen {

    private static final int NIGHTS_TO_SHOW = 3;

    public RatesScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Rate settings (manager)";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Show the current pricing policy");
        out.println("   2) Set the seasonal surcharge");
        out.println("   3) Clear the seasonal surcharge");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 3);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> showPolicy();
            case 2 -> setSurcharge();
            case 3 -> clearSurcharge();
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    private void showPolicy() throws HotelException {
        printSection("Current pricing policy");
        printInfo("Policy : " + context.pricing().describeCurrentPolicy());
        printInfo(String.format("Surcharge currently in force: %.0f%%",
                context.pricing().getSeasonalSurchargePercent()));
        out.println();
        out.println("    Nightly rate and a " + NIGHTS_TO_SHOW + "-night quote per room class:");
        out.printf("    %-10s %12s %16s%n", "Class", "Per night", "Quote (" + NIGHTS_TO_SHOW + " nights)");
        for (RoomClass roomClass : RoomClass.values()) {
            Room sample = context.rooms().all().stream()
                    .filter(room -> room.getRoomClass() == roomClass)
                    .findFirst()
                    .orElse(null);
            if (sample == null) {
                continue;
            }
            double quote = context.pricing().quote(sample, context.bookings().today(),
                    context.bookings().today().plusDays(NIGHTS_TO_SHOW));
            out.printf("    %-10s %12s %16s%n",
                    roomClass.getDisplayName(),
                    Money.format(sample.nightlyRate()),
                    Money.format(quote));
        }
        breadcrumbPause();
    }

    private void setSurcharge() throws HotelException {
        printSection("Set the seasonal surcharge");
        printInfo("The surcharge applies to every new quotation, it does not change existing "
                + "bookings.");
        printInfo(String.format("Allowed range: 0%% to %.0f%%.",
                SeasonalSurchargePricing.MAX_SURCHARGE_PERCENT));
        double percent = in.readAmount("    Surcharge in percent: ", 1,
                SeasonalSurchargePricing.MAX_SURCHARGE_PERCENT);
        context.pricing().setSeasonalSurcharge(percent);
        printSuccess(String.format("Seasonal surcharge set to %.0f%%. New policy: %s",
                percent, context.pricing().describeCurrentPolicy()));
        breadcrumbPause();
    }

    private void clearSurcharge() throws HotelException {
        printSection("Clear the seasonal surcharge");
        context.pricing().setSeasonalSurcharge(0);
        printSuccess("Seasonal surcharge cleared. New policy: "
                + context.pricing().describeCurrentPolicy());
        breadcrumbPause();
    }
}
