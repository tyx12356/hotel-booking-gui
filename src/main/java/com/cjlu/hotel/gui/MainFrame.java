package com.cjlu.hotel.gui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.gui.panels.LoginPanel;
import com.cjlu.hotel.model.Staff;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The application window.
 *
 * <p>It owns exactly two cards - the sign-in card and the signed-in workspace - and acts as
 * the {@link NavigationMediator} the screens talk to. The workspace is rebuilt on every
 * sign-in because its navigation rail depends on the role of the account, so signing in as
 * the manager and then as a receptionist never leaves a manager-only entry behind.</p>
 */
public final class MainFrame extends JFrame implements NavigationMediator {

    private static final long serialVersionUID = 1L;

    private static final String CARD_LOGIN = "login";
    private static final String CARD_SHELL = "shell";

    private final AppContext context;

    private final CardLayout rootLayout = new CardLayout();
    private final JPanel root = new JPanel(rootLayout);

    private ShellPanel shell;
    private Staff user;

    public MainFrame(AppContext context) {
        super("Grand Palace Hotel  -  Booking and Front Desk");
        this.context = context;

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                quit();
            }
        });

        root.setBackground(UiTheme.BACKGROUND);
        setContentPane(root);
        setSize(1320, 850);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        showLoginCard();
    }

    // ------------------------------------------------------------------ cards

    private void showLoginCard() {
        user = null;
        shell = null;
        root.removeAll();
        LoginPanel login = new LoginPanel(context, this::signedIn);
        root.add(login, CARD_LOGIN);
        rootLayout.show(root, CARD_LOGIN);
        root.revalidate();
        root.repaint();
        SwingUtilities.invokeLater(() -> login.initialFocus().requestFocusInWindow());
    }

    private void signedIn(Staff staff) {
        this.user = staff;
        this.shell = new ShellPanel(context, this, staff);
        root.removeAll();
        root.add(shell, CARD_SHELL);
        rootLayout.show(root, CARD_SHELL);
        root.revalidate();
        root.repaint();
        shell.open();
    }

    // ------------------------------------------------------------------ NavigationMediator

    @Override
    public void show(String card) {
        if (shell != null) {
            shell.showCard(card);
        }
    }

    @Override
    public void refresh() {
        if (shell != null) {
            shell.refreshCurrent();
        }
    }

    @Override
    public void status(String message) {
        if (shell != null) {
            shell.setStatus(message);
        }
    }

    @Override
    public void statusError(String message) {
        if (shell != null) {
            shell.setStatusError(message);
        }
    }

    @Override
    public Staff user() {
        return user;
    }

    @Override
    public void signOut() {
        showLoginCard();
    }

    // ------------------------------------------------------------------ closing

    private void quit() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Close the front desk and shut the database down?",
                "Leave the system", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            context.close();
        } catch (RuntimeException ignored) {
            // the window is going away either way; a shutdown warning is not worth a dialog
        }
        dispose();
        System.exit(0);
    }
}
