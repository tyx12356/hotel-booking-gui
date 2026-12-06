package com.cjlu.hotel.gui;

import com.cjlu.hotel.DatabaseTestBase;
import com.cjlu.hotel.gui.components.AppPanel;
import com.cjlu.hotel.gui.panels.BookingPanel;
import com.cjlu.hotel.gui.panels.DashboardPanel;
import com.cjlu.hotel.gui.panels.GuestPanel;
import com.cjlu.hotel.gui.panels.LoginPanel;
import com.cjlu.hotel.gui.panels.PaymentPanel;
import com.cjlu.hotel.gui.panels.RatesPanel;
import com.cjlu.hotel.gui.panels.ReportPanel;
import com.cjlu.hotel.gui.panels.RoomPanel;
import com.cjlu.hotel.model.Booking;
import com.cjlu.hotel.model.Guest;
import com.cjlu.hotel.model.PaymentMethod;
import com.cjlu.hotel.model.RoomClass;
import com.cjlu.hotel.model.Staff;
import org.junit.Before;
import org.junit.Test;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import static org.junit.Assert.assertTrue;

/**
 * Renders every screen off-screen and writes it to {@code target/gui-snapshots}.
 *
 * <p>A Swing window cannot be opened in a build, but its panels can be laid out and painted
 * into an image without a display. That makes this test useful twice: it fails if a panel
 * throws while being built or laid out, and it produces the screenshots used in the report
 * without anyone having to remember to take them.</p>
 */
public class GuiSnapshotTest extends DatabaseTestBase {

    private static final int WIDTH = 1320;
    private static final int HEIGHT = 850;

    private Staff manager;

    @Before
    public void seedDemonstrationData() throws Exception {
        UiTheme.install();

        Guest ada = context.guests().register("Ada Lovelace", "13800001234", "ID20260001",
                "ada@example.com");
        context.guests().register("Grace Hopper", "13900000001", "ID20260002",
                "grace@example.com");
        context.guests().register("Alan Turing", "13700000002", "ID20260003", null);

        LocalDate today = context.bookings().today();
        Booking first = context.bookings().create(ada.getId(), RoomClass.DELUXE, null,
                today, today.plusDays(3));
        context.bookings().recordPayment(first.getId(), 400.00, PaymentMethod.CARD);
        context.bookings().checkIn(first.getId());

        context.bookings().create(ada.getId(), RoomClass.SUITE, null,
                today.plusDays(2), today.plusDays(5));
        context.bookings().create(ada.getId(), RoomClass.STANDARD, null,
                today.plusDays(6), today.plusDays(13));

        manager = context.auth().login("manager", "manager123");
    }

    @Test
    public void everyScreenRendersWithoutFailing() throws Exception {
        snapshot("01-login", new LoginPanel(context, staff -> { }));
        snapshot("02-dashboard", panel(new DashboardPanel(context)));
        snapshot("03-guests", panel(new GuestPanel(context)));
        snapshot("04-rooms", panel(new RoomPanel(context)));
        snapshot("05-bookings", panel(new BookingPanel(context)));
        snapshot("06-payments", panel(new PaymentPanel(context)));
        snapshot("07-rates", panel(new RatesPanel(context)));
        snapshot("08-reports", panel(new ReportPanel(context)));

        ShellPanel shell = new ShellPanel(context, new StubMediator(manager), manager);
        shell.open();
        snapshot("09-workspace", shell);
    }

    private JComponent panel(AppPanel panel) {
        panel.attach(new StubMediator(manager));
        panel.onShow();
        return panel;
    }

    private static void snapshot(String name, JComponent component) throws Exception {
        component.setSize(WIDTH, HEIGHT);
        layOut(component);
        fixTableHeaders(component);
        layOut(component);

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(UiTheme.BACKGROUND);
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        component.printAll(graphics);
        graphics.dispose();

        Path target = Paths.get("target", "gui-snapshots", name + ".png");
        Files.createDirectories(target.getParent());
        ImageIO.write(image, "png", target.toFile());

        assertTrue("the snapshot of " + name + " should not be blank",
                Files.size(target) > 5_000);
        assertTrue("the snapshot of " + name + " should not be a flat colour",
                distinctColours(image) > 4);
    }

    /** Lays a component tree out without a display: doLayout only positions direct children. */
    private static void layOut(Component component) {
        component.doLayout();
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                layOut(child);
            }
        }
    }

    /**
     * Gives the column header of every table a size.
     *
     * <p>Outside a real window the scroll pane never sizes its column-header viewport, so
     * the header would be missing from the screenshot even though it appears on screen.
     * Sizing it by hand keeps the snapshots faithful.</p>
     */
    private static void fixTableHeaders(Component component) {
        if (component instanceof javax.swing.JScrollPane scrollPane
                && scrollPane.getViewport().getView() instanceof javax.swing.JTable table) {
            javax.swing.table.JTableHeader header = table.getTableHeader();
            if (header != null) {
                // Outside a window JTable never installs its header into the scroll pane,
                // because that happens in addNotify(). Do it by hand.
                if (scrollPane.getColumnHeader() == null) {
                    scrollPane.setColumnHeaderView(header);
                }
                int height = header.getPreferredSize().height;
                header.setSize(table.getWidth(), height);
                javax.swing.JViewport headerViewport = scrollPane.getColumnHeader();
                if (headerViewport != null) {
                    headerViewport.setViewSize(new java.awt.Dimension(table.getWidth(), height));
                    headerViewport.setViewPosition(new java.awt.Point(0, 0));
                    headerViewport.doLayout();
                }
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                fixTableHeaders(child);
            }
        }
    }

    private static int distinctColours(BufferedImage image) {
        java.util.Set<Integer> colours = new java.util.HashSet<>();
        for (int x = 0; x < image.getWidth(); x += 7) {
            for (int y = 0; y < image.getHeight(); y += 7) {
                colours.add(image.getRGB(x, y));
                if (colours.size() > 8) {
                    return colours.size();
                }
            }
        }
        return colours.size();
    }

    /** A mediator that does nothing, so the panels can be rendered in isolation. */
    private static final class StubMediator implements NavigationMediator {

        private final Staff user;

        private StubMediator(Staff user) {
            this.user = user;
        }

        @Override
        public void show(String card) {
        }

        @Override
        public void refresh() {
        }

        @Override
        public void status(String message) {
        }

        @Override
        public void statusError(String message) {
        }

        @Override
        public Staff user() {
            return user;
        }

        @Override
        public void signOut() {
        }
    }
}
