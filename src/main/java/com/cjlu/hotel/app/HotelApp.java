package com.cjlu.hotel.app;

import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.ui.ConsoleUI;

import java.nio.file.Path;

/**
 * Entry point of the console edition of the Grand Palace Hotel system.
 *
 * <p>Project 2's main entry point is {@code com.cjlu.hotel.gui.HotelGuiApp}; this class is
 * kept because it costs nothing and it demonstrates the point of the layered architecture:
 * the same services, the same database and the same business rules, driven by a different
 * presentation. Both entry points ask {@link AppPaths} where the data lives, so they always
 * open the same database.</p>
 *
 * <p>The optional first argument {@code resume} or {@code resume-main} is used only by the
 * demonstration video to drop straight into a signed-in session; any other first argument
 * is treated as the data folder.</p>
 */
public final class HotelApp {

    /** Folder, relative to the application home, that holds the database files. */
    public static final String DEFAULT_DATA_DIRECTORY = AppPaths.DEFAULT_DATA_DIRECTORY;

    private HotelApp() {
        // application class: no instances
    }

    public static void main(String[] args) {
        Path dataDirectory = AppPaths.resolveDataDirectory(args);
        boolean resume = args != null && args.length > 0 && "resume".equalsIgnoreCase(args[0]);
        boolean resumeMain = args != null && args.length > 0
                && "resume-main".equalsIgnoreCase(args[0]);
        try {
            AppContext context = AppContext.bootstrap(dataDirectory);
            try {
                ConsoleUI ui = new ConsoleUI(context);
                if (resume) {
                    ui.resumeFromBookingCreated();
                } else if (resumeMain) {
                    ui.resumeToMainMenu();
                } else {
                    ui.run();
                }
            } finally {
                context.close();
            }
        } catch (HotelException | RuntimeException fatal) {
            System.out.println();
            System.out.println("  [x] The system could not start: " + fatal.getMessage());
            System.exit(1);
        }
    }
}
