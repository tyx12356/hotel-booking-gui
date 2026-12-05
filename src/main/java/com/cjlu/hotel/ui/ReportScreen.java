package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.service.OccupancyReport;

import java.io.PrintStream;
import java.time.LocalDate;

/**
 * Management reporting screen (functional requirement FR-11), manager only.
 */
public class ReportScreen extends AbstractScreen {

    private static final int DEFAULT_WINDOW_DAYS = 30;

    public ReportScreen(AppContext context, InputReader in, PrintStream out) {
        super(context, in, out);
    }

    @Override
    public String getTitle() {
        return "Occupancy and revenue report (manager)";
    }

    @Override
    protected boolean show() throws HotelException {
        printHeader();
        out.println("   1) Report for a period I choose");
        out.println("   2) Report for today");
        out.println("   3) Report for the last " + DEFAULT_WINDOW_DAYS + " days");
        out.println("   0) Back to the main menu");
        printNavigationHint();

        int choice = in.readMenuChoice("  Select an option: ", 0, 3);
        switch (choice) {
            case 0 -> {
                return false;
            }
            case 1 -> reportForPeriod();
            case 2 -> report(LocalDate.now(), LocalDate.now());
            case 3 -> report(LocalDate.now().minusDays(DEFAULT_WINDOW_DAYS - 1L), LocalDate.now());
            default -> printInfo("Unknown option.");
        }
        return true;
    }

    private void reportForPeriod() throws HotelException {
        printSection("Report period");
        LocalDate from = in.readDate("    From (yyyy-MM-dd / today / -30): ");
        LocalDate to = in.readDate("    To   (yyyy-MM-dd / today)      : ");
        report(from, to);
    }

    private void report(LocalDate from, LocalDate to) throws HotelException {
        OccupancyReport report = context.reports().occupancyAndRevenue(from, to);
        out.println();
        out.println(report.render());
        breadcrumbPause();
    }
}
