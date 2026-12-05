package com.cjlu.hotel.gui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.panels.BookingPanel;
import com.cjlu.hotel.gui.panels.DashboardPanel;
import com.cjlu.hotel.gui.panels.GuestPanel;
import com.cjlu.hotel.gui.panels.PaymentPanel;
import com.cjlu.hotel.gui.panels.RatesPanel;
import com.cjlu.hotel.gui.panels.ReportPanel;
import com.cjlu.hotel.gui.panels.RoomPanel;
import com.cjlu.hotel.model.Staff;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The signed-in workspace: a header, a navigation rail, the screen cards and a status bar.
 *
 * <p>The rail is built from the signed-in account's own permissions
 * ({@code canManageRoomRates()}, {@code canViewReports()}), so the manager-only screens do
 * not exist at all for a receptionist instead of being disabled. Every screen is created
 * once and reused, which keeps the window state (filters, selection) while the user moves
 * around.</p>
 */
public final class ShellPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public static final String DASHBOARD = "dashboard";
    public static final String GUESTS = "guests";
    public static final String ROOMS = "rooms";
    public static final String BOOKINGS = "bookings";
    public static final String PAYMENTS = "payments";
    public static final String RATES = "rates";
    public static final String REPORTS = "reports";

    private final AppContext context;
    private final NavigationMediator nav;
    private final Staff user;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final Map<String, AppPanel> panels = new LinkedHashMap<>();
    private final Map<String, RoundedButton> railButtons = new LinkedHashMap<>();
    private final JLabel statusMessage = new JLabel(" ");

    private String currentCard = DASHBOARD;

    public ShellPanel(AppContext context, NavigationMediator nav, Staff user) {
        this.context = context;
        this.nav = nav;
        this.user = user;

        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);

        content.setBackground(UiTheme.BACKGROUND);
        register(DASHBOARD, "Dashboard", new DashboardPanel(context));
        register(GUESTS, "Guests", new GuestPanel(context));
        register(ROOMS, "Rooms", new RoomPanel(context));
        register(BOOKINGS, "Bookings", new BookingPanel(context));
        register(PAYMENTS, "Payments", new PaymentPanel(context));
        if (user.canManageRoomRates()) {
            register(RATES, "Rates", new RatesPanel(context));
        }
        if (user.canViewReports()) {
            register(REPORTS, "Reports", new ReportPanel(context));
        }

        add(buildHeader(), BorderLayout.NORTH);
        add(buildRail(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private void register(String key, String label, AppPanel panel) {
        panel.attach(nav);
        panels.put(key, panel);
        content.add(panel, key);

        RoundedButton button = UiTheme.navButton(label);
        button.setActiveFill(UiTheme.NAVY_SELECTED);
        button.addActionListener(event -> nav.show(key));
        railButtons.put(key, button);
    }

    /**
     * Opens the workspace on the dashboard.
     */
    public void open() {
        showCard(DASHBOARD);
    }

    /**
     * Switches to one of the registered cards and refreshes it.
     */
    public void showCard(String key) {
        AppPanel panel = panels.get(key);
        if (panel == null) {
            return;
        }
        currentCard = key;
        cardLayout.show(content, key);
        railButtons.forEach((name, button) -> button.setActive(name.equals(key)));
        statusMessage.setText(" ");
        panel.onShow();
    }

    /**
     * Reloads the card that is currently visible.
     */
    public void refreshCurrent() {
        AppPanel panel = panels.get(currentCard);
        if (panel != null) {
            panel.onShow();
        }
    }

    public void setStatus(String message) {
        statusMessage.setForeground(UiTheme.MUTED);
        statusMessage.setText(message);
    }

    public void setStatusError(String message) {
        statusMessage.setForeground(UiTheme.DANGER);
        statusMessage.setText(message);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UiTheme.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 18));
        header.setPreferredSize(new Dimension(0, 66));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("GRAND PALACE HOTEL");
        name.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 16));
        name.setForeground(UiTheme.GOLD);
        JLabel strapline = new JLabel("Booking and front desk  -  desktop edition");
        strapline.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 11));
        strapline.setForeground(new java.awt.Color(0xB9C7D6));
        brand.add(Box.createVerticalGlue());
        brand.add(name);
        brand.add(Box.createVerticalStrut(2));
        brand.add(strapline);
        brand.add(Box.createVerticalGlue());
        header.add(brand, BorderLayout.WEST);

        JPanel account = new JPanel();
        account.setOpaque(false);
        account.setLayout(new BoxLayout(account, BoxLayout.X_AXIS));
        JLabel who = new JLabel(user.getName() + "  \u00B7  " + user.getRole());
        who.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 12));
        who.setForeground(java.awt.Color.WHITE);
        who.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14));
        account.add(who);

        RoundedButton signOut = UiTheme.secondaryButton("Sign out");
        signOut.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 12));
        signOut.addActionListener(event -> nav.signOut());
        account.add(signOut);
        header.add(account, BorderLayout.EAST);
        return header;
    }

    private JPanel buildRail() {
        JPanel rail = new JPanel();
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setBackground(UiTheme.NAVY);
        rail.setPreferredSize(new Dimension(212, 0));
        rail.setBorder(BorderFactory.createEmptyBorder(18, 10, 16, 10));

        JLabel section = new JLabel("WORKSPACE");
        section.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 10));
        section.setForeground(new java.awt.Color(0x8CA3BC));
        section.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
        section.setAlignmentX(LEFT_ALIGNMENT);
        rail.add(section);

        for (RoundedButton button : railButtons.values()) {
            button.setAlignmentX(LEFT_ALIGNMENT);
            rail.add(button);
            rail.add(Box.createVerticalStrut(2));
        }
        rail.add(Box.createVerticalGlue());

        JLabel version = new JLabel("Project 2  \u00B7  v2.0");
        version.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 10));
        version.setForeground(new java.awt.Color(0x7F96AE));
        version.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        version.setAlignmentX(LEFT_ALIGNMENT);
        rail.add(version);
        return rail;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(UiTheme.CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 22, 6, 18)));

        statusMessage.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 11));
        statusMessage.setForeground(UiTheme.MUTED);
        bar.add(statusMessage, BorderLayout.WEST);

        JLabel store = new JLabel("Derby embedded  \u00B7  " + context.dataDirectory());
        store.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 10));
        store.setForeground(new java.awt.Color(0x9AA8B6));
        store.setHorizontalAlignment(SwingConstants.RIGHT);
        bar.add(store, BorderLayout.EAST);
        return bar;
    }
}
