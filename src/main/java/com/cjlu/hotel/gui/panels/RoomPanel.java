package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.DateField;
import com.cjlu.hotel.gui.components.FormPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.RoomStatus;
import com.cjlu.hotel.util.Money;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The room stock: what the hotel has, what it can sell tonight, and what is out of order.
 *
 * <p>"Status" and "availability" are deliberately two different things here. A room can be
 * physically <em>available</em> and still not <em>sellable</em> for a given date range,
 * because a booking holds it. The availability check therefore asks the service for a date
 * range instead of filtering the status column, which is exactly the distinction the first
 * AI-generated screen got wrong.</p>
 */
public final class RoomPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final TableModel<Room> model = new TableModel<>(
            TableModel.column("Room", String.class, Room::getRoomNumber),
            TableModel.column("Floor", Integer.class, Room::getFloor),
            TableModel.column("Class", String.class,
                    room -> room.getRoomClass().getDisplayName()),
            TableModel.column("Per night", String.class,
                    room -> Money.format(room.nightlyRate())),
            TableModel.column("Max guests", Integer.class, Room::maxOccupancy),
            TableModel.column("Status", String.class,
                    room -> room.getStatus().getDisplayName()),
            TableModel.column("Facilities", String.class, Room::amenities));

    private final JTable table = UiTheme.table();
    private final JLabel summary = UiTheme.muted(" ");

    private final JComboBox<String> classFilter = new JComboBox<>(
            new String[]{"All classes", "Standard", "Deluxe", "Suite"});
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "Available", "Occupied", "Out of service"});

    public RoomPanel(AppContext context) {
        super(context);

        table.setModel(model);
        table.setAutoCreateRowSorter(true);
        UiTheme.setColumnWidths(table, 70, 60, 110, 110, 90, 130, 260);

        classFilter.addActionListener(event -> reload());
        statusFilter.addActionListener(event -> reload());

        RoundedButton availability = UiTheme.primaryButton("Check availability");
        availability.addActionListener(event -> openAvailability());

        RoundedButton outOfService = UiTheme.secondaryButton("Take out of service");
        outOfService.addActionListener(event -> changeStatus(true));

        RoundedButton backInService = UiTheme.secondaryButton("Return to service");
        backInService.addActionListener(event -> changeStatus(false));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiTheme.fieldLabel("Class"));
        toolbar.add(classFilter);
        toolbar.add(javax.swing.Box.createHorizontalStrut(8));
        toolbar.add(UiTheme.fieldLabel("Status"));
        toolbar.add(statusFilter);
        toolbar.add(javax.swing.Box.createHorizontalStrut(12));
        toolbar.add(outOfService);
        toolbar.add(backInService);

        JPanel main = UiTheme.card();
        main.setLayout(new BorderLayout(0, 12));
        main.add(toolbar, BorderLayout.NORTH);
        main.add(UiTheme.scroll(table), BorderLayout.CENTER);
        main.add(summary, BorderLayout.SOUTH);

        add(header(availability), BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Rooms";
    }

    @Override
    public String subtitle() {
        return "Room stock, nightly rates and what can be sold for a given period";
    }

    @Override
    public void onShow() {
        reload();
    }

    private void reload() {
        try {
            List<Room> rooms = context.rooms().all();
            String selectedClass = (String) classFilter.getSelectedItem();
            String selectedStatus = (String) statusFilter.getSelectedItem();

            List<Room> filtered = new ArrayList<>();
            for (Room room : rooms) {
                if (!"All classes".equals(selectedClass)
                        && !room.getRoomClass().getDisplayName().equals(selectedClass)) {
                    continue;
                }
                if (!"All statuses".equals(selectedStatus)
                        && !room.getStatus().getDisplayName().equals(selectedStatus)) {
                    continue;
                }
                filtered.add(room);
            }
            model.setRows(filtered);

            long available = rooms.stream()
                    .filter(room -> room.getStatus() == RoomStatus.AVAILABLE).count();
            long occupied = rooms.stream()
                    .filter(room -> room.getStatus() == RoomStatus.OCCUPIED).count();
            long out = rooms.size() - available - occupied;
            summary.setText(String.format("%d room(s) shown of %d  \u00B7  %d available  \u00B7  "
                    + "%d occupied  \u00B7  %d out of service",
                    filtered.size(), rooms.size(), available, occupied, out));
            nav.status("Room list refreshed");
        } catch (RuntimeException failure) {
            nav.statusError("The room list could not be read: " + failure.getMessage());
        }
    }

    private void changeStatus(boolean takeOut) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showInfo(this, "Select a room in the table first.");
            return;
        }
        Room room = model.row(table.convertRowIndexToModel(row));
        if (room == null) {
            return;
        }
        try {
            if (takeOut) {
                context.rooms().takeOutOfService(room);
                nav.status("Room " + room.getRoomNumber() + " is now out of service.");
            } else {
                context.rooms().returnToService(room);
                nav.status("Room " + room.getRoomNumber() + " is back in service.");
            }
            reload();
        } catch (HotelException | RuntimeException failure) {
            showProblem(this, failure);
        }
    }

    private void openAvailability() {
        DateField from = new DateField(LocalDate.now());
        DateField to = new DateField(LocalDate.now().plusDays(1));
        JComboBox<String> roomClass = new JComboBox<>(
                new String[]{"Any class", "Standard", "Deluxe", "Suite"});

        FormPanel form = new FormPanel()
                .addRow("Arrival", from)
                .addRow("Departure", to)
                .addRow("Class", roomClass)
                .addFullWidth(UiTheme.muted("Dates accept today, tomorrow, +3 or yyyy-MM-dd."))
                .withPreferredWidth(420);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, "Check availability",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                LocalDate arrival = from.value();
                LocalDate departure = to.value();
                int index = roomClass.getSelectedIndex();
                RoomClass wanted = index <= 0 ? null : RoomClass.values()[index - 1];
                List<Room> bookable = context.rooms().bookableRooms(wanted, arrival, departure);
                showAvailability(arrival, departure, bookable);
                return;
            } catch (HotelException | RuntimeException failure) {
                showProblem(this, failure);
            }
        }
    }

    private void showAvailability(LocalDate from, LocalDate to, List<Room> bookable) {
        TableModel<Room> resultModel = new TableModel<>(
                TableModel.column("Room", String.class, Room::getRoomNumber),
                TableModel.column("Class", String.class,
                        room -> room.getRoomClass().getDisplayName()),
                TableModel.column("Per night", String.class,
                        room -> Money.format(room.nightlyRate())),
                TableModel.column("Quantity", Integer.class, Room::maxOccupancy));
        resultModel.setRows(bookable);

        JTable result = UiTheme.table();
        result.setModel(resultModel);
        UiTheme.setColumnWidths(result, 80, 130, 130, 100);

        JScrollPane pane = new JScrollPane(result);
        pane.setPreferredSize(new Dimension(520, 260));
        pane.getViewport().setBackground(UiTheme.CARD);

        String heading = bookable.isEmpty()
                ? "No room is free from " + from + " to " + to + "."
                : bookable.size() + " room(s) free from " + from + " to " + to;
        JOptionPane.showMessageDialog(this, pane, heading, JOptionPane.PLAIN_MESSAGE);
    }
}
