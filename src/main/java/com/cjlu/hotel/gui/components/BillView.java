package com.cjlu.hotel.gui.components;

import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Payment;
import com.cjlu.hotel.util.Money;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Renders one booking as a bill: the stay, the money and the payment history.
 *
 * <p>The same component is used by the bill dialogue on the bookings screen and by the
 * detail panel on the payments screen, so a guest can never be quoted two different totals
 * depending on which screen the receptionist happens to have open.</p>
 */
public final class BillView extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel reference = factValue();
    private final JLabel guest = factValue();
    private final JLabel room = factValue();
    private final JLabel stay = factValue();
    private final JLabel policy = factValue();
    private final JLabel status = factValue();
    private final JLabel total = factValue();
    private final JLabel paid = factValue();
    private final JLabel outstanding = factValue();

    private final TableModel<Payment> payments = new TableModel<>(
            TableModel.column("Payment", String.class, Payment::getId),
            TableModel.column("Amount", String.class,
                    payment -> Money.format(payment.getAmount())),
            TableModel.column("Method", String.class,
                    payment -> payment.getMethod().getDisplayName()),
            TableModel.column("When", String.class,
                    payment -> payment.getPaidAt().toString().replace('T', ' ')));

    private final JTable paymentTable = UiTheme.table();

    private final JPanel body = new JPanel();

    public BillView() {
        setLayout(new BorderLayout(0, 10));
        setOpaque(false);
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        add(body, BorderLayout.CENTER);
        clear();
    }

    /**
     * @param booking the booking to show, or {@code null} to show the empty state
     */
    public void display(Booking booking) {
        body.removeAll();
        if (booking == null) {
            body.add(UiTheme.muted("Select a booking to see its bill."));
            body.revalidate();
            body.repaint();
            return;
        }
        reference.setText(booking.getId());
        guest.setText(booking.getGuest().getName() + "  (" + booking.getGuest().getId() + ")");
        room.setText(booking.getRoom().getRoomNumber() + "  \u00B7  "
                + booking.getRoom().getRoomClass().getDisplayName());
        stay.setText(booking.getCheckIn() + "  \u2192  " + booking.getCheckOut()
                + "   (" + booking.nights() + " night(s))");
        policy.setText(booking.getPricingPolicy());
        status.setText(booking.getStatus().getDisplayName());

        total.setText(Money.format(booking.totalAmount()));
        paid.setText(Money.format(booking.amountPaid()));
        outstanding.setText(Money.format(booking.balance()));
        outstanding.setForeground(booking.balance() > 0.005 ? UiTheme.WARNING : UiTheme.SUCCESS);

        addRow("Reference", reference);
        addRow("Guest", guest);
        addRow("Room", room);
        addRow("Stay", stay);
        addRow("Price policy", policy);
        addRow("Status", status);

        body.add(Box.createVerticalStrut(10));
        JPanel rule = new JPanel();
        rule.setBackground(UiTheme.BORDER);
        rule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        rule.setPreferredSize(new Dimension(10, 1));
        body.add(rule);
        body.add(Box.createVerticalStrut(8));

        addMoneyRow("Amount payable", total);
        addMoneyRow("Paid so far", paid);
        addMoneyRow("Outstanding", outstanding);

        body.add(Box.createVerticalStrut(12));
        JLabel heading = UiTheme.sectionTitle("Payments");
        heading.setAlignmentX(LEFT_ALIGNMENT);
        body.add(heading);
        body.add(Box.createVerticalStrut(6));

        payments.setRows(booking.getPayments());
        paymentTable.setModel(payments);
        UiTheme.setColumnWidths(paymentTable, 70, 80, 90, 130);
        javax.swing.JScrollPane pane = UiTheme.scroll(paymentTable);
        pane.setPreferredSize(new Dimension(320, 120));
        pane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        pane.setAlignmentX(LEFT_ALIGNMENT);
        body.add(pane);

        if (booking.getCancellationCharge() > 0) {
            body.add(Box.createVerticalStrut(8));
            JLabel fee = UiTheme.muted("Late cancellation fee: "
                    + Money.format(booking.getCancellationCharge()));
            fee.setForeground(UiTheme.DANGER);
            fee.setAlignmentX(LEFT_ALIGNMENT);
            body.add(fee);
        }

        body.revalidate();
        body.repaint();
    }

    /**
     * Shows the empty state.
     */
    public void clear() {
        display(null);
    }

    private void addRow(String caption, JLabel value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(UiTheme.fieldLabel(caption), BorderLayout.WEST);
        row.add(value, BorderLayout.EAST);
        body.add(row);
        body.add(Box.createVerticalStrut(2));
    }

    private void addMoneyRow(String caption, JLabel value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(UiTheme.fieldLabel(caption), BorderLayout.WEST);
        value.setHorizontalAlignment(JLabel.RIGHT);
        row.add(value, BorderLayout.EAST);
        body.add(row);
    }

    private static JLabel factValue() {
        JLabel label = new JLabel();
        label.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 13));
        label.setForeground(UiTheme.TEXT);
        label.setHorizontalAlignment(JLabel.RIGHT);
        label.setBorder(BorderFactory.createEmptyBorder());
        return label;
    }
}
