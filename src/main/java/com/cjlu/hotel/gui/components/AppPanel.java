package com.cjlu.hotel.gui.components;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.gui.NavigationMediator;
import com.cjlu.hotel.gui.UiTheme;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;

/**
 * Base class of the eight screens.
 *
 * <p>It fixes the page furniture every screen shares - the padding, the title block and the
 * action strip on the right - so that a panel only has to describe its own table, form and
 * buttons. It also gives the panels one place to report a business error, which keeps the
 * same dialog style everywhere.</p>
 */
public abstract class AppPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final AppContext context;

    protected NavigationMediator nav;

    protected AppPanel(AppContext context) {
        this.context = context;
        setLayout(new BorderLayout(0, 16));
        setBackground(UiTheme.BACKGROUND);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(22, 26, 20, 26));
    }

    /**
     * Called once, right after the panel has been added to the window.
     */
    public final void attach(NavigationMediator mediator) {
        this.nav = mediator;
    }

    /**
     * @return the heading shown at the top of the panel
     */
    public abstract String title();

    /**
     * @return the one-line explanation printed under the heading
     */
    public String subtitle() {
        return "";
    }

    /**
     * Called every time the card becomes visible; screens reload their data here.
     */
    public void onShow() {
        // most screens load their data here
    }

    /**
     * Builds the title block plus the optional action buttons on the right.
     *
     * @param actions buttons or other components shown on the right of the heading
     */
    protected JComponent header(JComponent... actions) {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UiTheme.pageTitle(title()));
        if (!subtitle().isBlank()) {
            titles.add(javax.swing.Box.createVerticalStrut(4));
            titles.add(UiTheme.muted(subtitle()));
        }
        header.add(titles, BorderLayout.WEST);

        if (actions.length > 0) {
            JPanel strip = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            strip.setOpaque(false);
            for (JComponent action : actions) {
                strip.add(action);
            }
            header.add(strip, BorderLayout.EAST);
        }
        return header;
    }

    /**
     * Shows a business error in the standard dialog. Never used for programming errors.
     */
    protected void showProblem(Component parent, Exception failure) {
        JOptionPane.showMessageDialog(parent,
                failure.getMessage() == null ? failure.toString() : failure.getMessage(),
                "Cannot continue", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Shows an information dialog with the standard styling.
     */
    protected void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, title(), JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * @return {@code true} when the user confirmed a destructive action
     */
    protected boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /**
     * A label placed above a form field, used by every dialog.
     */
    protected static JComponent labelled(String text, JComponent field) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
        wrapper.setOpaque(false);
        wrapper.add(UiTheme.fieldLabel(text), BorderLayout.NORTH);
        wrapper.add(field, BorderLayout.CENTER);
        return wrapper;
    }

    /**
     * A label / value pair used in the bill and report summaries.
     */
    protected static JComponent fact(String label, String value, java.awt.Color colour) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(UiTheme.fieldLabel(label), BorderLayout.WEST);
        javax.swing.JLabel amount = UiTheme.value(value, colour);
        amount.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(amount, BorderLayout.EAST);
        return row;
    }
}
