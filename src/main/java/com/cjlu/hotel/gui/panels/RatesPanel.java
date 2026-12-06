package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.gui.components.TableModel;
import com.cjlu.hotel.model.Room;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.SeasonalSurchargePricing;
import com.cjlu.hotel.util.Money;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Rate settings for the manager (functional requirement FR-12).
 *
 * <p>The screen shows the effect of a change before it is made permanent: the table quotes
 * a three-night stay for each class using the policy that is currently in force, so the
 * manager sees the price the next guest will be quoted rather than an abstract percentage.
 * Existing reservations keep the price frozen at the time they were made, and the caption
 * says so.</p>
 */
public final class RatesPanel extends AppPanel {

    private static final long serialVersionUID = 1L;

    private static final int NIGHTS_IN_SAMPLE = 3;

    private final JLabel policy = new JLabel(" ");
    private final JLabel surchargeNow = new JLabel(" ");

    private final JSpinner surcharge = new JSpinner(new SpinnerNumberModel(0, 0, 100, 1));

    private final TableModel<RoomClass> model = new TableModel<>(
            TableModel.column("Class", String.class, RoomClass::getDisplayName),
            TableModel.column("Rooms", Integer.class, roomClass -> 0),
            TableModel.column("Nightly rate", String.class, roomClass -> ""),
            TableModel.column("Sample " + NIGHTS_IN_SAMPLE + "-night quote", String.class,
                    roomClass -> ""));

    private final JTable table = UiTheme.table();

    public RatesPanel(AppContext context) {
        super(context);

        table.setModel(model);
        UiTheme.setColumnWidths(table, 180, 100, 160, 200);

        RoundedButton apply = UiTheme.primaryButton("Apply surcharge");
        apply.addActionListener(event -> applySurcharge());

        RoundedButton clear = UiTheme.secondaryButton("Clear");
        clear.addActionListener(event -> {
            try {
                context.pricing().setSeasonalSurcharge(0);
                onShow();
                nav.status("Seasonal surcharge cleared.");
            } catch (HotelException | RuntimeException failure) {
                showProblem(this, failure);
            }
        });

        policy.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 15));
        policy.setForeground(UiTheme.NAVY);
        surchargeNow.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 13));
        surchargeNow.setForeground(UiTheme.MUTED);

        JPanel current = new JPanel();
        current.setOpaque(false);
        current.setLayout(new javax.swing.BoxLayout(current, javax.swing.BoxLayout.Y_AXIS));
        current.add(policy);
        current.add(javax.swing.Box.createVerticalStrut(4));
        current.add(surchargeNow);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.setOpaque(false);
        controls.add(UiTheme.fieldLabel("Seasonal surcharge (%)"));
        controls.add(surcharge);
        controls.add(apply);
        controls.add(clear);

        JPanel settingsCard = UiTheme.card();
        settingsCard.setLayout(new BorderLayout(0, 12));
        settingsCard.add(UiTheme.sectionTitle("Pricing policy in force"), BorderLayout.NORTH);
        settingsCard.add(current, BorderLayout.CENTER);
        settingsCard.add(controls, BorderLayout.SOUTH);

        RoundedPanel tableCard = UiTheme.card();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.add(UiTheme.sectionTitle("Rack rates and a sample quotation"), BorderLayout.NORTH);
        tableCard.add(UiTheme.scroll(table), BorderLayout.CENTER);
        JLabel note = UiTheme.muted("Changing the surcharge affects new quotations only; "
                + "bookings already made keep the price they were quoted.");
        tableCard.add(note, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(settingsCard, BorderLayout.NORTH);
        body.add(tableCard, BorderLayout.CENTER);

        add(header(), BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Rates";
    }

    @Override
    public String subtitle() {
        return "Seasonal surcharge and the resulting quotations  (manager only)";
    }

    @Override
    public void onShow() {
        double percent = context.pricing().getSeasonalSurchargePercent();
        surcharge.setValue((int) Math.round(percent));
        policy.setText(context.pricing().describeCurrentPolicy());
        surchargeNow.setText(percent <= 0
                ? "No seasonal surcharge is in force."
                : String.format("A %.0f%% seasonal surcharge applies to new quotations.", percent));

        List<Room> rooms = context.rooms().all();
        Map<RoomClass, Integer> counts = context.rooms().inventory();
        TableModel<RoomClass> rateModel = new TableModel<>(
                TableModel.column("Class", String.class, RoomClass::getDisplayName),
                TableModel.column("Rooms", Integer.class,
                        roomClass -> counts.getOrDefault(roomClass, 0)),
                TableModel.column("Nightly rate", String.class,
                        roomClass -> Money.format(rateOf(rooms, roomClass))),
                TableModel.column("Sample " + NIGHTS_IN_SAMPLE + "-night quote", String.class,
                        roomClass -> quoteOf(rooms, roomClass)));
        rateModel.setRows(Arrays.asList(RoomClass.values()));
        table.setModel(rateModel);
        UiTheme.setColumnWidths(table, 180, 100, 160, 200);
        nav.status("Maximum permitted surcharge: "
                + String.format("%.0f%%", SeasonalSurchargePricing.MAX_SURCHARGE_PERCENT));
    }

    private void applySurcharge() {
        try {
            double percent = ((Number) surcharge.getValue()).doubleValue();
            context.pricing().setSeasonalSurcharge(percent);
            onShow();
            nav.status(String.format("Seasonal surcharge set to %.0f%%. New policy: %s",
                    percent, context.pricing().describeCurrentPolicy()));
        } catch (HotelException | RuntimeException failure) {
            showProblem(this, failure);
        }
    }

    private static Room sampleOf(List<Room> rooms, RoomClass roomClass) {
        return rooms.stream()
                .filter(room -> room.getRoomClass() == roomClass)
                .findFirst()
                .orElse(null);
    }

    private static double rateOf(List<Room> rooms, RoomClass roomClass) {
        Room sample = sampleOf(rooms, roomClass);
        return sample == null ? 0 : sample.nightlyRate();
    }

    private String quoteOf(List<Room> rooms, RoomClass roomClass) {
        Room sample = sampleOf(rooms, roomClass);
        if (sample == null) {
            return "-";
        }
        LocalDate today = context.bookings().today();
        try {
            return Money.format(context.pricing().quote(sample, today,
                    today.plusDays(NIGHTS_IN_SAMPLE)));
        } catch (HotelException impossible) {
            return "-";
        }
    }
}
