package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.util.Money;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

/**
 * Landing screen: the four numbers a front desk needs at the start of a shift, plus the
 * arrivals and departures of the day.
 *
 * <p>This screen is the one GenAI first produced as a wall of ten equally-sized tiles. It
 * was cut down to the four figures that actually change a decision (what can I sell
 * tonight, how full are we, who is arriving, how much is still owed) because a dashboard
 * where everything is highlighted highlights nothing.</p>
 */
public final class DashboardPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel availableValue = UiTheme.value("0", UiTheme.SUCCESS);
    private final JLabel occupancyValue = UiTheme.value("0%", UiTheme.NAVY);
    private final JLabel arrivalsValue = UiTheme.value("0", UiTheme.NAVY);
    private final JLabel outstandingValue = UiTheme.value("0.00", UiTheme.WARNING);

    private final JLabel arrivalsCaption = UiTheme.sectionTitle("Arrivals today");
    private final JLabel departuresCaption = UiTheme.sectionTitle("Departures today");

    private final TableModel<Booking> arrivalsModel = bookingColumns();
    private final TableModel<Booking> departuresModel = bookingColumns();
    private final JTable arrivalsTable = table(arrivalsModel);
    private final JTable departuresTable = table(departuresModel);

    public DashboardPanel(AppContext context) {
        super(context);

        RoundedButton refresh = UiTheme.secondaryButton("Refresh");
        refresh.addActionListener(event -> onShow());

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(kpi("Rooms sellable tonight", availableValue, "not out of service, not blocked"));
        kpis.add(kpi("Occupancy tonight", occupancyValue, "share of the room stock"));
        kpis.add(kpi("Arrivals today", arrivalsValue, "reservations starting today"));
        kpis.add(kpi("Outstanding balance", outstandingValue, "owed across all bookings"));

        JPanel tables = new JPanel(new GridLayout(1, 2, 14, 0));
        tables.setOpaque(false);
        tables.add(tableCard(arrivalsCaption, arrivalsTable));
        tables.add(tableCard(departuresCaption, departuresTable));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(kpis, BorderLayout.NORTH);
        body.add(tables, BorderLayout.CENTER);

        add(header(refresh), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Front desk overview";
    }

    @Override
    public String subtitle() {
        return "What is happening in the hotel today";
    }

    @Override
    public void onShow() {
        List<Booking> all = context.bookings().all();
        LocalDate today = context.bookings().today();
        List<Room> rooms = context.rooms().all();

        long soldTonight = all.stream()
                .filter(Booking::holdsRoom)
                .filter(booking -> !booking.getCheckIn().isAfter(today)
                        && booking.getCheckOut().isAfter(today))
                .map(booking -> booking.getRoom().getRoomNumber())
                .distinct()
                .count();
        double occupancy = rooms.isEmpty() ? 0 : soldTonight * 100.0 / rooms.size();

        List<Booking> arrivals = all.stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .filter(booking -> booking.getCheckIn().equals(today))
                .toList();
        List<Booking> departures = all.stream()
                .filter(booking -> booking.getStatus() != BookingStatus.CANCELLED)
                .filter(booking -> booking.getCheckOut().equals(today))
                .toList();

        availableValue.setText(String.valueOf(
                context.rooms().bookableRooms(null, today, today.plusDays(1)).size()));
        occupancyValue.setText(String.format("%.0f%%", occupancy));
        arrivalsValue.setText(String.valueOf(arrivals.size()));
        outstandingValue.setText(Money.format(context.bookings().outstandingBalance()));

        arrivalsCaption.setText("Arrivals today (" + arrivals.size() + ")");
        departuresCaption.setText("Departures today (" + departures.size() + ")");
        arrivalsModel.setRows(arrivals);
        departuresModel.setRows(departures);

        nav.status("Today is " + today + "  \u00B7  " + rooms.size() + " rooms  \u00B7  "
                + all.size() + " bookings on file");
    }

    // ------------------------------------------------------------------ building blocks

    private static TableModel<Booking> bookingColumns() {
        return new TableModel<>(
                TableModel.column("Ref", String.class, Booking::getId),
                TableModel.column("Guest", String.class, booking -> booking.getGuest().getName()),
                TableModel.column("Room", String.class,
                        booking -> booking.getRoom().getRoomNumber()),
                TableModel.column("Nights", Integer.class, Booking::nights),
                TableModel.column("Total", String.class,
                        booking -> Money.format(booking.totalAmount())),
                TableModel.column("Status", String.class,
                        booking -> booking.getStatus().getDisplayName()));
    }

    private static JTable table(TableModel<Booking> model) {
        JTable table = UiTheme.table();
        table.setModel(model);
        table.setAutoCreateRowSorter(true);
        UiTheme.setColumnWidths(table, 80, 150, 60, 60, 90, 110);
        return table;
    }

    private JComponent kpi(String caption, JLabel value, String hint) {
        RoundedPanel card = UiTheme.card();
        card.setLayout(new BorderLayout(0, 6));
        value.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 26));
        card.add(UiTheme.fieldLabel(caption), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(UiTheme.muted(hint), BorderLayout.SOUTH);
        return card;
    }

    private JComponent tableCard(JLabel caption, JTable table) {
        RoundedPanel card = UiTheme.card();
        card.setLayout(new BorderLayout(0, 10));
        card.add(caption, BorderLayout.NORTH);
        card.add(UiTheme.scroll(table), BorderLayout.CENTER);
        return card;
    }

    /** Exposed so the colour of the occupancy figure can be tuned in one place. */
    private Color occupancyColour() {
        return UiTheme.NAVY;
    }
}
