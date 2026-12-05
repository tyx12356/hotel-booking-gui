package com.cjlu.hotel.ui;

/**
 * Control-flow signal used by the console so that the user can leave any prompt.
 *
 * <p>The front desk must be able to abandon an operation half way through and to close the
 * program from any question. Rather than returning a status code from every one of the
 * dozens of read methods, {@link InputReader} raises this unchecked signal, and the console
 * shell catches it once. It never carries a meaningful stack trace, because it is ordinary
 * navigation and not an error.</p>
 */
public final class NavigationSignal extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** What the user asked for. */
    public enum Kind {
        /** Abandon the current operation and go back one menu. */
        BACK,
        /** Return to the sign-in screen. */
        LOGOUT,
        /** Close the application. */
        QUIT
    }

    private final Kind kind;

    private NavigationSignal(Kind kind, String message) {
        super(message, null, false, false);
        this.kind = kind;
    }

    /**
     * @return a signal that unwinds to the previous menu.
     */
    public static NavigationSignal back() {
        return new NavigationSignal(Kind.BACK, "back");
    }

    /**
     * @return a signal that unwinds to the sign-in screen.
     */
    public static NavigationSignal logout() {
        return new NavigationSignal(Kind.LOGOUT, "logout");
    }

    /**
     * @return a signal that unwinds out of the program.
     */
    public static NavigationSignal quit() {
        return new NavigationSignal(Kind.QUIT, "quit");
    }

    public Kind getKind() {
        return kind;
    }
}
