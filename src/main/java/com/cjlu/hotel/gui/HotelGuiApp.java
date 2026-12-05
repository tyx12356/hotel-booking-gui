package com.cjlu.hotel.gui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.app.AppPaths;
import com.cjlu.hotel.exception.HotelException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;

/**
 * Entry point of the desktop application.
 *
 * <p>Three things happen before the first window appears: the data folder is resolved
 * relative to the program rather than to the working directory (so the application can be
 * moved freely), the Derby database is started and its schema created, and the look and
 * feel is installed. If any of that fails the user gets one clear dialog instead of a stack
 * trace on a console they cannot see.</p>
 */
public final class HotelGuiApp {

    private HotelGuiApp() {
        // application class: no instances
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("This is a desktop application and needs a graphical display.");
            System.exit(2);
        }
        UiTheme.install();
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // keep the default look and feel; the application styles its own widgets anyway
        }

        Path dataDirectory = AppPaths.resolveDataDirectory(args);
        try {
            AppContext context = AppContext.bootstrap(dataDirectory);
            SwingUtilities.invokeLater(() -> new MainFrame(context).setVisible(true));
        } catch (HotelException | RuntimeException fatal) {
            JOptionPane.showMessageDialog(null,
                    "The system could not start.\n\n" + fatal.getMessage(),
                    "Grand Palace Hotel", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
