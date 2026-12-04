package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.BillView;
import com.cjlu.hotel.gui.components.DateField;
import com.cjlu.hotel.gui.components.FormPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.BookingStatus;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.util.Money;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;

/**
 * Reservation desk: the booking list plus the four transitions a reservation can go through.
 *
 * <p>The buttons are always all visible, but the action on the selected row is checked
 * against the booking's own state before anything happens, so clicking "Check in" on a
 * cancelled booking produces a sentence the receptionist can act on instead of a stack
 * trace. Settling a bill before check-out is enforced by the domain model, not by this
 * screen, which is why the same rule still holds if the console is used instead.</p>
 */
public final class BookingPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final TableModel<Booking> model = new TableModel<>(
            TableModel.column("Ref", String.class, Booking::getId),
            TableModel.column("Guest", String.class, booking -> booking.getGuest().getName()),
            TableModel.column("Room", String.class,
                    booking -> booking.getRoom().getRoomNumber()),
            TableModel.column("Arrival", String.class,
                    booking -> booking.getCheckIn().toString()),
            TableModel.column("Departure", String.class,
                    booking -> booking.getCheckOut().toString()),
            TableModel.column("Nights", Integer.class, Booking::nights),
            TableModel.column("Total", String.class,
                    booking -> Money.format(booking.totalAmount())),
            TableModel.column("Paid", String.class,
                    booking -> Money.format(booking.amountPaid())),
            TableModel.column("Balance", String.class,
                    booking -> Money.format(booking.balance())),
            TableModel.column("Status", String.class,
                    booking -> booking.getStatus().getDisplayName()));

    private final JTable table = UiTheme.table();
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "Reserved", "Checked in", "Checked out", "Cancelled"});

    public BookingPanel(AppContext context) {
        super(context);

        table.setModel(model);
        table.setAutoCreateRowSorter(true);
        UiTheme.setColumnWidths(table, 80, 160, 60, 100, 100, 60, 90, 90, 90, 110);

        statusFilter.addActionListener(event -> reload());

        RoundedButton create = UiTheme.primaryButton("New booking");
        create.addActionListener(event -> openBookingDialog());

        RoundedButton checkIn = UiTheme.secondaryButton("Check in");
        checkIn.addActionListener(event -> transition("check in", booking ->
                context.bookings().checkIn(booking.getId())));

        RoundedButton checkOut = UiTheme.secondaryButton("Check out");
        checkOut.addActionListener(event -> transition("check out", booking ->
                context.bookings().checkOut(booking.getId())));

        RoundedButton cancel = UiTheme.dangerButton("Cancel booking");
        cancel.addActionListener(event -> cancelSelected());

        RoundedButton bill = UiTheme.secondaryButton("Show bill");
        bill.addActionListener(event -> showBill());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiTheme.fieldLabel("Status"));
        toolbar.add(statusFilter);
        toolbar.add(javax.swing.Box.createHorizontalStrut(12));
        toolbar.add(checkIn);
        toolbar.add(checkOut);
        toolbar.add(cancel);
        toolbar.add(bill);

        JPanel main = UiTheme.card();
        main.setLayout(new BorderLayout(0, 12));
        main.add(toolbar, BorderLayout.NORTH);
        main.add(UiTheme.scroll(table), BorderLayout.CENTER);

        add(header(create), BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Bookings";
    }

    @Override
    public String subtitle() {
        return "Create a reservation, check a guest in or out, cancel, or open the bill";
    }

    @Override
    public void onShow() {
        reload();
    }

    private void reload() {
        try {
            List<Booking> bookings = context.bookings().all();
            String filter = (String) statusFilter.getSelectedItem();
            if (filter != null && !"All statuses".equals(filter)) {
                BookingStatus wanted = switch (filter) {
                    case "Reserved" -> BookingStatus.RESERVED;
                    case "Checked in" -> BookingStatus.CHECKED_IN;
                    case "Checked out" -> BookingStatus.CHECKED_OUT;
                    default -> BookingStatus.CANCELLED;
                };
                bookings = bookings.stream()
                        .filter(booking -> booking.getStatus() == wanted)
                        .toList();
            }
            model.setRows(bookings);
            nav.status(bookings.size() + " booking(s) listed");
        } catch (RuntimeException failure) {
            nav.statusError("The booking list could not be read: " + failure.getMessage());
        }
    }

    private Booking selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showInfo(this, "Select a booking in the table first.");
            return null;
        }
        return model.row(table.convertRowIndexToModel(row));
    }

    @FunctionalInterface
    private interface BookingAction {
        Booking apply(Booking booking) throws HotelException;
    }

    private void transition(String description, BookingAction action) {
        Booking booking = selected();
        if (booking == null) {
            return;
        }
        try {
            action.apply(booking);
            nav.status("Booking " + booking.getId() + " : " + description + " done.");
            reload();
        } catch (HotelException | RuntimeException failure) {
            showProblem(this, failure);
        }
    }

    private void cancelSelected() {
        Booking booking = selected();
        if (booking == null) {
            return;
        }
        if (!confirm(this, "Cancel booking " + booking.getId() + " for "
                + booking.getGuest().getName() + "?\n\n"
                + "A cancellation less than " + Booking.FREE_CANCELLATION_DAYS
                + " days before arrival is charged one night.")) {
            return;
        }
        try {
            context.bookings().cancel(booking.getId());
            nav.status("Booking " + booking.getId() + " cancelled.");
            reload();
        } catch (HotelException | RuntimeException failure) {
            showProblem(this, failure);
        }
    }

    private void showBill() {
        Booking booking = selected();
        if (booking == null) {
            return;
        }
        BillView view = new BillView();
        view.display(booking);
        JScrollPane pane = new JScrollPane(view);
        pane.setBorder(null);
        pane.setPreferredSize(new Dimension(430, 460));
        pane.getViewport().setBackground(UiTheme.CARD);
        JOptionPane.showMessageDialog(this, pane, "Bill for " + booking.getId(),
                JOptionPane.PLAIN_MESSAGE);
    }

    private void openBookingDialog() {
        List<Guest> guests = context.guests().all();
        if (guests.isEmpty()) {
            if (confirm(this, "No guest is registered yet.\n\nOpen the guest register now?")) {
                nav.show("guests");
            }
            return;
        }

        JComboBox<Guest> guestBox = new JComboBox<>(guests.toArray(new Guest[0]));
        guestBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Guest guest) {
                    setText(guest.getId() + "  \u00B7  " + guest.getName()
                            + "  \u00B7  " + guest.getPhone());
                }
                return this;
            }
        });

        JComboBox<String> classBox = new JComboBox<>(
                new String[]{"Standard", "Deluxe", "Suite"});
        DateField arrival = new DateField(LocalDate.now());
        DateField departure = new DateField(LocalDate.now().plusDays(1));

        FormPanel form = new FormPanel()
                .addRow("Guest", guestBox)
                .addRow("Room class", classBox)
                .addRow("Arrival", arrival)
                .addRow("Departure", departure)
                .addFullWidth(UiTheme.muted("The system assigns the first free room of the "
                        + "chosen class. Long stays are discounted automatically."))
                .withPreferredWidth(470);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, "New reservation",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                Guest guest = (Guest) guestBox.getSelectedItem();
                RoomClass roomClass = RoomClass.values()[classBox.getSelectedIndex()];
                Booking booking = context.bookings().create(guest.getId(), roomClass, null,
                        arrival.value(), departure.value());
                reload();
                nav.status("Booking " + booking.getId() + " created in room "
                        + booking.getRoom().getRoomNumber() + ".");
                showInfo(this, "Booking " + booking.getId() + " created.\n\n"
                        + "Room        : " + booking.getRoom().getRoomNumber() + "  ("
                        + booking.getRoom().getRoomClass().getDisplayName() + ")\n"
                        + "Stay        : " + booking.getCheckIn() + " to " + booking.getCheckOut()
                        + "  (" + booking.nights() + " night(s))\n"
                        + "Total       : " + Money.format(booking.totalAmount()) + "\n"
                        + "Price policy: " + booking.getPricingPolicy());
                return;
            } catch (HotelException | RuntimeException failure) {
                showProblem(this, failure);
            }
        }
    }
}
