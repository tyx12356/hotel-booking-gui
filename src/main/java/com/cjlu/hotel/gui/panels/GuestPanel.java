package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.FormPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.util.Money;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Guest register: search, create and correct guest records, and look at one guest's
 * booking history.
 *
 * <p>The form is reopened with the values the user typed after a validation failure instead
 * of being closed by the error dialog. That single decision is what turns a rejected
 * identity document from "start again" into "fix one field".</p>
 */
public final class GuestPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final TableModel<Guest> model = new TableModel<>(
            TableModel.column("Id", String.class, Guest::getId),
            TableModel.column("Name", String.class, Guest::getName),
            TableModel.column("Phone", String.class, Guest::getPhone),
            TableModel.column("Document", String.class, Guest::getIdNumber),
            TableModel.column("E-mail", String.class, Guest::getEmail));

    private final JTable table = UiTheme.table();

    private final JTextField search = UiTheme.textField(24);

    public GuestPanel(AppContext context) {
        super(context);

        table.setModel(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTheme.setColumnWidths(table, 80, 220, 140, 160, 220);

        RoundedButton newGuest = UiTheme.primaryButton("New guest");
        newGuest.addActionListener(event -> openEditor(null));

        RoundedButton searchButton = UiTheme.secondaryButton("Search");
        searchButton.addActionListener(event -> reload());

        RoundedButton clear = UiTheme.secondaryButton("Clear");
        clear.addActionListener(event -> {
            search.setText("");
            reload();
        });

        RoundedButton edit = UiTheme.secondaryButton("Edit selected");
        edit.addActionListener(event -> withSelection(this::openEditor));

        RoundedButton history = UiTheme.secondaryButton("Booking history");
        history.addActionListener(event -> withSelection(this::showHistory));

        search.addActionListener(event -> reload());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(search);
        toolbar.add(searchButton);
        toolbar.add(clear);
        toolbar.add(edit);
        toolbar.add(history);

        JPanel main = UiTheme.card();
        main.setLayout(new BorderLayout(0, 12));
        main.add(toolbar, BorderLayout.NORTH);
        main.add(UiTheme.scroll(table), BorderLayout.CENTER);

        add(header(newGuest), BorderLayout.NORTH);
        add(main, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Guests";
    }

    @Override
    public String subtitle() {
        return "Search the register, register a new guest or correct an existing record";
    }

    @Override
    public void onShow() {
        reload();
    }

    private void reload() {
        try {
            List<Guest> guests = context.guests().search(search.getText());
            model.setRows(guests);
            nav.status(guests.size() + " guest(s) listed");
        } catch (RuntimeException failure) {
            nav.statusError("The guest list could not be read: " + failure.getMessage());
        }
    }

    private void withSelection(java.util.function.Consumer<Guest> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showInfo(this, "Select a guest in the table first.");
            return;
        }
        Guest guest = model.row(table.convertRowIndexToModel(row));
        if (guest != null) {
            action.accept(guest);
        }
    }

    private void openEditor(Guest existing) {
        JTextField name = UiTheme.textField(20);
        JTextField phone = UiTheme.textField(20);
        JTextField document = UiTheme.textField(20);
        JTextField email = UiTheme.textField(20);
        if (existing != null) {
            name.setText(existing.getName());
            phone.setText(existing.getPhone());
            document.setText(existing.getIdNumber());
            email.setText(existing.getEmail());
        }

        FormPanel form = new FormPanel()
                .addRow("Full name", name)
                .addRow("Phone (digits)", phone)
                .addRow("Identity document", document)
                .addRow("E-mail (optional)", email)
                .withPreferredWidth(430);

        String heading = existing == null ? "Register a guest" : "Edit guest " + existing.getId();
        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, heading,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                if (existing == null) {
                    Guest created = context.guests().register(name.getText(), phone.getText(),
                            document.getText(), email.getText());
                    nav.status("Guest " + created.getId() + " registered.");
                } else {
                    context.guests().update(existing.getId(), name.getText(), phone.getText(),
                            document.getText(), email.getText());
                    nav.status("Guest " + existing.getId() + " updated.");
                }
                reload();
                return;
            } catch (HotelException | RuntimeException failure) {
                showProblem(this, failure);
            }
        }
    }

    private void showHistory(Guest guest) {
        List<Booking> bookings = context.bookings().byGuest(guest.getId());
        TableModel<Booking> historyModel = new TableModel<>(
                TableModel.column("Ref", String.class, Booking::getId),
                TableModel.column("Room", String.class,
                        booking -> booking.getRoom().getRoomNumber()),
                TableModel.column("Arrival", String.class,
                        booking -> booking.getCheckIn().toString()),
                TableModel.column("Departure", String.class,
                        booking -> booking.getCheckOut().toString()),
                TableModel.column("Total", String.class,
                        booking -> Money.format(booking.totalAmount())),
                TableModel.column("Status", String.class,
                        booking -> booking.getStatus().getDisplayName()));
        historyModel.setRows(bookings);

        JTable historyTable = UiTheme.table();
        historyTable.setModel(historyModel);
        UiTheme.setColumnWidths(historyTable, 80, 70, 100, 100, 100, 120);

        JScrollPane pane = new JScrollPane(historyTable);
        pane.setPreferredSize(new Dimension(720, 240));
        pane.getViewport().setBackground(UiTheme.CARD);

        if (bookings.isEmpty()) {
            showInfo(this, guest.getName() + " (" + guest.getId() + ") has no bookings yet.");
        } else {
            JOptionPane.showMessageDialog(this, pane,
                    "Bookings of " + guest.getName() + " (" + bookings.size() + ")",
                    JOptionPane.PLAIN_MESSAGE);
        }
    }
}
