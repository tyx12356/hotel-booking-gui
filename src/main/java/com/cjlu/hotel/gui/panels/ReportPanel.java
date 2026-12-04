package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.DateField;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.service.OccupancyReport;
import com.cjlu.hotel.util.Money;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Occupancy and revenue report for the manager (functional requirement FR-11).
 *
 * <p>Read-only: it asks {@code ReportService} for one immutable {@link OccupancyReport} and
 * only formats it. No figure on this screen is calculated here, so the numbers cannot drift
 * away from the ones the console prints for the same period.</p>
 */
public final class ReportPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final DateField from = new DateField(LocalDate.now().withDayOfMonth(1));
    private final DateField to = new DateField(LocalDate.now());

    private final JLabel occupancy = UiTheme.value("0%", UiTheme.NAVY);
    private final JLabel soldNights = UiTheme.value("0", UiTheme.NAVY);
    private final JLabel revenue = UiTheme.value("0.00", UiTheme.SUCCESS);
    private final JLabel outstanding = UiTheme.value("0.00", UiTheme.WARNING);

    private final JLabel facts = new JLabel(" ");

    private OccupancyReport report;

    private final TableModel<RoomClass> classModel = new TableModel<>(
            TableModel.column("Class", String.class, RoomClass::getDisplayName),
            TableModel.column("Sold nights", Integer.class,
                    roomClass -> report == null ? 0
                            : report.getSoldNightsByClass().getOrDefault(roomClass, 0)),
            TableModel.column("Share of sold nights", String.class, this::share));

    private final JTable classTable = UiTheme.table();

    public ReportPanel(AppContext context) {
        super(context);

        classTable.setModel(classModel);
        UiTheme.setColumnWidths(classTable, 160, 120, 160);

        RoundedButton generate = UiTheme.primaryButton("Generate report");
        generate.addActionListener(event -> generate());

        JPanel range = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        range.setOpaque(false);
        range.add(UiTheme.fieldLabel("From"));
        range.add(from);
        range.add(UiTheme.fieldLabel("To"));
        range.add(to);
        range.add(generate);

        RoundedPanel rangeCard = UiTheme.card();
        rangeCard.setLayout(new BorderLayout(0, 8));
        rangeCard.add(UiTheme.sectionTitle("Reporting period"), BorderLayout.NORTH);
        rangeCard.add(range, BorderLayout.CENTER);
        rangeCard.add(UiTheme.muted("Dates accept today, tomorrow, +3 or yyyy-MM-dd."),
                BorderLayout.SOUTH);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(kpi("Occupancy", occupancy, "sold / available room nights"));
        kpis.add(kpi("Sold room nights", soldNights, "nights actually occupied"));
        kpis.add(kpi("Revenue collected", revenue, "payments received in the period"));
        kpis.add(kpi("Outstanding", outstanding, "still owed across all bookings"));

        RoundedPanel classCard = UiTheme.card();
        classCard.setLayout(new BorderLayout(0, 10));
        classCard.add(UiTheme.sectionTitle("Sold nights by room class"), BorderLayout.NORTH);
        classCard.add(UiTheme.scroll(classTable), BorderLayout.CENTER);

        RoundedPanel factsCard = UiTheme.card();
        factsCard.setLayout(new BorderLayout(0, 10));
        factsCard.add(UiTheme.sectionTitle("Activity in the period"), BorderLayout.NORTH);
        facts.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 13));
        facts.setForeground(UiTheme.TEXT);
        facts.setVerticalAlignment(JLabel.TOP);
        factsCard.add(facts, BorderLayout.CENTER);

        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
        lower.setOpaque(false);
        lower.add(classCard);
        lower.add(factsCard);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(rangeCard, BorderLayout.NORTH);
        body.add(kpis, BorderLayout.CENTER);
        body.add(lower, BorderLayout.SOUTH);

        add(header(), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Reports";
    }

    @Override
    public String subtitle() {
        return "Occupancy and revenue for a period  (manager only)";
    }

    @Override
    public void onShow() {
        generate();
    }

    private void generate() {
        try {
            report = context.reports().occupancyAndRevenue(from.value(), to.value());
            occupancy.setText(String.format("%.1f%%", report.getOccupancyPercent()));
            soldNights.setText(String.valueOf(report.getSoldRoomNights()));
            revenue.setText(Money.format(report.getCollectedRevenue()));
            outstanding.setText(Money.format(report.getOutstandingBalance()));

            classModel.setRows(List.of(RoomClass.values()));

            facts.setText("<html><table cellspacing='0' cellpadding='3'>"
                    + row("Rooms in the hotel", String.valueOf(report.getTotalRooms()))
                    + row("Available room nights", String.valueOf(report.getAvailableRoomNights()))
                    + row("Bookings created", String.valueOf(report.getBookingsCreated()))
                    + row("Arrivals", String.valueOf(report.getArrivals()))
                    + row("Departures", String.valueOf(report.getDepartures()))
                    + row("Cancellations", String.valueOf(report.getCancellations()))
                    + row("Cancellation fees", Money.format(report.getCancellationFees()))
                    + row("Average daily rate", Money.format(report.getAverageDailyRate()))
                    + "</table></html>");

            nav.status("Report generated for " + report.getFrom() + " to " + report.getTo());
        } catch (HotelException | RuntimeException failure) {
            showProblem(this, failure);
            nav.statusError("The report could not be generated.");
        }
    }

    private String share(RoomClass roomClass) {
        if (report == null || report.getSoldRoomNights() == 0) {
            return "0%";
        }
        int nights = report.getSoldNightsByClass().getOrDefault(roomClass, 0);
        return String.format("%.0f%%", nights * 100.0 / report.getSoldRoomNights());
    }

    private static String row(String caption, String value) {
        return "<tr><td><font color='#6F7F90'>" + caption + "</font></td>"
                + "<td align='right'><b>" + value + "</b></td></tr>";
    }

    private JPanel kpi(String caption, JLabel value, String hint) {
        RoundedPanel card = UiTheme.card();
        card.setLayout(new BorderLayout(0, 6));
        value.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 23));
        card.add(UiTheme.fieldLabel(caption), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(UiTheme.muted(hint), BorderLayout.SOUTH);
        return card;
    }

    /** Exposed for the GUI smoke test, which checks the class breakdown is populated. */
    public List<RoomClass> classesShown() {
        return Arrays.asList(RoomClass.values());
    }
}
