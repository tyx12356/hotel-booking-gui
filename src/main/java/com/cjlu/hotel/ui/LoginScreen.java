package com.cjlu.hotel.ui;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.model.Staff;

import java.io.PrintStream;

/**
 * Sign-in screen (functional requirement FR-10).
 *
 * <p>This screen is deliberately not a {@link AbstractScreen}: it runs before there is a
 * session, and its result is the authenticated {@link Staff} object whose role then decides
 * which menu entries the shell offers.</p>
 */
public class LoginScreen {

    private static final int WIDTH = 78;

    private final AppContext context;
    private final InputReader in;
    private final PrintStream out;

    public LoginScreen(AppContext context, InputReader in, PrintStream out) {
        this.context = context;
        this.in = in;
        this.out = out;
    }

    /**
     * Repeatedly asks for credentials until they are accepted.
     *
     * @return the authenticated member of staff
     * @throws NavigationSignal when the user quits the program
     */
    public Staff login() {
        while (true) {
            out.println();
            out.println("=".repeat(WIDTH));
            out.println("  GRAND PALACE HOTEL  -  Staff sign-in");
            out.println("=".repeat(WIDTH));
            out.println("  Front desk accounts available on this machine:");
            out.println("  " + context.auth().describeAvailableAccounts());
            out.println();
            out.println("  (q = quit the program)");

            String username = in.readText("  User name : ", "User name");
            String password = in.readPassword("  Password  : ");
            if (password == null || password.isEmpty()) {
                out.println();
                out.println("  [x] The password cannot be empty.");
                continue;
            }
            try {
                Staff account = context.auth().login(username, password);
                out.println();
                out.println("  [ok] Signed in as " + account.getName()
                        + " (" + account.getRole() + ").");
                return account;
            } catch (HotelException rejected) {
                out.println();
                out.println("  [x] " + rejected.getMessage());
                out.println("  Please try again.");
            }
        }
    }
}
