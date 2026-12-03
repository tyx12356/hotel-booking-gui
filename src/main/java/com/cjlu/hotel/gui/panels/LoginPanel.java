package com.cjlu.hotel.gui.panels;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.gui.UiTheme;
import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;
import com.cjlu.hotel.model.Staff;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;

/**
 * The sign-in card shown before anyone is authenticated.
 *
 * <p>Three things were deliberately changed from the layout the generator first produced:
 * the credentials are a small, centred card rather than a full-width form (a login should
 * not look like a data-entry screen); the available demo accounts are printed as a quiet
 * hint instead of being pre-filled into the fields (pre-filling hides what the user is
 * expected to type); and a failed attempt keeps the typed user name, clears only the
 * password and puts the caret back in it, so the second attempt is one keystroke away.</p>
 */
public final class LoginPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final Consumer<Staff> onSuccess;

    private final JTextField username = UiTheme.textField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JLabel error = new JLabel(" ");
    private final RoundedButton signIn = UiTheme.primaryButton("Sign in");

    public LoginPanel(AppContext context, Consumer<Staff> onSuccess) {
        this.context = context;
        this.onSuccess = onSuccess;
        setLayout(new GridBagLayout());
        setBackground(UiTheme.NAVY);
        add(buildCard());
        signIn.addActionListener(event -> attemptSignIn());
        password.addActionListener(event -> attemptSignIn());
        username.addActionListener(event -> password.requestFocusInWindow());
    }

    private RoundedPanel buildCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), 16, Color.WHITE, null);
        card.setBorder(BorderFactory.createEmptyBorder(32, 38, 28, 38));
        card.setPreferredSize(new Dimension(440, 452));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("GRAND PALACE HOTEL");
        brand.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 21));
        brand.setForeground(UiTheme.NAVY);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        content.add(brand);

        JLabel tagline = new JLabel("Booking and front desk system");
        tagline.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 13));
        tagline.setForeground(UiTheme.MUTED);
        tagline.setAlignmentX(LEFT_ALIGNMENT);
        content.add(tagline);

        content.add(Box.createVerticalStrut(22));
        content.add(rule());
        content.add(Box.createVerticalStrut(18));

        JLabel prompt = new JLabel("Sign in to continue");
        prompt.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 14));
        prompt.setForeground(UiTheme.TEXT);
        prompt.setAlignmentX(LEFT_ALIGNMENT);
        content.add(prompt);

        content.add(Box.createVerticalStrut(14));
        content.add(fullWidth(labelledField("User name", username)));
        content.add(Box.createVerticalStrut(12));
        content.add(fullWidth(labelledField("Password", password)));

        content.add(Box.createVerticalStrut(10));
        error.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 12));
        error.setForeground(UiTheme.DANGER);
        error.setAlignmentX(LEFT_ALIGNMENT);
        content.add(error);

        content.add(Box.createVerticalStrut(14));
        content.add(fullWidth(signIn));

        content.add(Box.createVerticalStrut(18));
        JLabel hintTitle = UiTheme.muted("Demo accounts");
        JLabel hintLine = UiTheme.muted("reception / reception123   \u00B7   manager / manager123");
        hintTitle.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 11));
        hintLine.setFont(new Font(UiTheme.FONT_FAMILY, Font.PLAIN, 11));
        hintTitle.setAlignmentX(LEFT_ALIGNMENT);
        hintLine.setAlignmentX(LEFT_ALIGNMENT);
        content.add(hintTitle);
        content.add(Box.createVerticalStrut(2));
        content.add(hintLine);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel labelledField(String caption, javax.swing.JComponent field) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 5));
        wrapper.setOpaque(false);
        JLabel label = UiTheme.fieldLabel(caption);
        wrapper.add(label, BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(0, 34));
        wrapper.add(field, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel fullWidth(javax.swing.JComponent component) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(component, BorderLayout.CENTER);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                component.getPreferredSize().height + 22));
        return wrapper;
    }

    private JPanel rule() {
        JPanel line = new JPanel();
        line.setBackground(UiTheme.BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        return line;
    }

    private void attemptSignIn() {
        error.setText(" ");
        try {
            Staff staff = context.auth().login(username.getText(),
                    new String(password.getPassword()));
            password.setText("");
            onSuccess.accept(staff);
        } catch (HotelException | RuntimeException failure) {
            error.setText(failure.getMessage());
            password.selectAll();
            password.requestFocusInWindow();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UiTheme.NAVY);
        g2.fillRect(0, 0, getWidth(), getHeight());
        // a soft gold arc in the corner, so the sign-in screen is not a flat block of navy
        g2.setColor(new Color(0x2A4A72));
        g2.fillOval(-180, getHeight() - 260, 520, 520);
        g2.setColor(new Color(0x24425F));
        g2.fillOval(getWidth() - 220, -160, 380, 380);
        g2.dispose();
        super.paintComponent(graphics);
    }

    /**
     * @return the field that should receive the caret when the card is first shown
     */
    public javax.swing.JComponent initialFocus() {
        return username;
    }
}
