package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.BillView;
import com.cjlu.hotel.gui.components.FormPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.util.Money;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;

/**
 * Billing: pick a booking on the left, see the bill on the right, take a payment.
 *
 * <p>This is the one screen where the two halves are deliberately linked by a selection
 * listener rather than by a button: the receptionist reads the outstanding balance and types
 * it, so the figure must be in sight while the payment dialogue is open. The amount field
 * is pre-filled with exactly that balance for the same reason.</p>
 */
public final class PaymentPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private final TableModel<Booking> model = new TableModel<>(
            TableModel.column("Ref", String.class, Booking::getId),
            TableModel.column("Guest", String.class, booking -> booking.getGuest().getName()),
            TableModel.column("Room", String.class,
                    booking -> booking.getRoom().getRoomNumber()),
            TableModel.column("Total", String.class,
                    booking -> Money.format(booking.totalAmount())),
            TableModel.column("Paid", String.class,
                    booking -> Money.format(booking.amountPaid())),
            TableModel.column("Balance", String.class,
                    booking -> Money.format(booking.balance())),
            TableModel.column("Status", String.class,
                    booking -> booking.getStatus().getDisplayName()));

    private final JTable table = UiTheme.table();
    private final BillView bill = new BillView();
    private final RoundedButton record = UiTheme.primaryButton("Record payment");

    public PaymentPanel(AppContext context) {
        super(context);

        table.setModel(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiTheme.setColumnWidths(table, 80, 150, 60, 90, 90, 90, 110);
        table.getSelectionModel().addListSelectionListener(this::selectionChanged);

        record.addActionListener(event -> openPaymentDialog());

        RoundedPanel listCard = UiTheme.card();
        listCard.setLayout(new BorderLayout(0, 10));
        listCard.add(UiTheme.sectionTitle("Bookings"), BorderLayout.NORTH);
        listCard.add(UiTheme.scroll(table), BorderLayout.CENTER);

        RoundedPanel detailCard = UiTheme.card();
        detailCard.setLayout(new BorderLayout(0, 10));
        detailCard.add(UiTheme.sectionTitle("Bill"), BorderLayout.NORTH);
        detailCard.add(bill, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, detailCard);
        split.setResizeWeight(0.62);
        split.setDividerLocation(0.62);
        split.setDividerSize(10);
        split.setBorder(null);
        split.setOpaque(false);

        add(header(record), BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Payments";
    }

    @Override
    public String subtitle() {
        return "Outstanding balances and the payment ledger";
    }

    @Override
    public void onShow() {
        reload();
    }

    private void reload() {
        try {
            List<Booking> bookings = context.bookings().all();
            model.setRows(bookings);
            double outstanding = bookings.stream().mapToDouble(Booking::balance).sum();
            nav.status(bookings.size() + " booking(s)  \u00B7  outstanding "
                    + Money.format(outstanding));
            table.clearSelection();
            bill.clear();
            record.setEnabled(false);
        } catch (RuntimeException failure) {
            nav.statusError("The billing list could not be read: " + failure.getMessage());
        }
    }

    private void selectionChanged(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }
        Booking booking = selected();
        bill.display(booking);
        record.setEnabled(booking != null && booking.balance() > 0.005);
    }

    private Booking selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return model.row(table.convertRowIndexToModel(row));
    }

    private void openPaymentDialog() {
        Booking booking = selected();
        if (booking == null) {
            showInfo(this, "Select a booking first.");
            return;
        }
        if (booking.balance() <= 0.005) {
            showInfo(this, "Booking " + booking.getId() + " is already settled.");
            return;
        }

        JTextField amount = UiTheme.textField(12);
        amount.setText(String.format(java.util.Locale.ROOT, "%.2f", booking.balance()));
        JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Card", "Bank transfer"});

        FormPanel form = new FormPanel()
                .addRow("Booking", new javax.swing.JLabel(booking.getId()))
                .addRow("Outstanding", new javax.swing.JLabel(Money.format(booking.balance())))
                .addRow("Amount", amount)
                .addRow("Method", method)
                .withPreferredWidth(380);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, "Record a payment",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                double value;
                try {
                    value = Double.parseDouble(amount.getText().trim());
                } catch (NumberFormatException notANumber) {
                    throw new ValidationException("\"" + amount.getText()
                            + "\" is not an amount.");
                }
                PaymentMethod chosen = PaymentMethod.values()[method.getSelectedIndex()];
                context.bookings().recordPayment(booking.getId(), value, chosen);
                reload();
                selectBooking(booking.getId());
                nav.status("Payment of " + Money.format(value) + " recorded for "
                        + booking.getId() + ".");
                return;
            } catch (HotelException | RuntimeException failure) {
                showProblem(this, failure);
            }
        }
    }

    private void selectBooking(String bookingId) {
        for (int row = 0; row < model.getRowCount(); row++) {
            Booking booking = model.row(row);
            if (booking != null && booking.getId().equals(bookingId)) {
                table.setRowSelectionInterval(row, row);
                return;
            }
        }
    }
}
