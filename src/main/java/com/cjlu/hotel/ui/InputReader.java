package com.cjlu.hotel.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Every read from the keyboard goes through this class.
 *
 * <p>Centralising input is what makes the console robust: invalid numbers, unknown dates
 * and blank mandatories are rejected here with a clear message, and the caller only ever
 * sees a valid value. Navigation is uniform at every prompt:</p>
 * <ul>
 *   <li>{@code 0} &nbsp;- go back (abandon the current operation)</li>
 *   <li>{@code q} &nbsp;- quit the program</li>
 * </ul>
 */
public class InputReader {

    private final BufferedReader reader;
    private final PrintStream out;

    public InputReader(PrintStream out) {
        this.out = out;
        this.reader = new BufferedReader(new InputStreamReader(System.in));
    }

    // ------------------------------------------------------------------ raw input

    /**
     * Reads one line and normalises it.
     *
     * @return the trimmed line
     * @throws NavigationSignal when the user asked to quit, or the input stream ended
     */
    public String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        String line;
        try {
            line = reader.readLine();
        } catch (IOException failure) {
            throw NavigationSignal.quit();
        }
        if (line == null) {
            // End of input (for example piped input): treat it as "quit" instead of looping.
            throw NavigationSignal.quit();
        }
        String trimmed = line.trim();
        if (trimmed.equalsIgnoreCase("q") || trimmed.equalsIgnoreCase("quit")
                || trimmed.equalsIgnoreCase("exit")) {
            throw NavigationSignal.quit();
        }
        return trimmed;
    }

    /**
     * Reads a password without echoing it when a real console is attached, and falls back
     * to plain input when the program is started from an IDE that has no console.
     */
    public String readPassword(String prompt) {
        java.io.Console console = System.console();
        if (console != null) {
            out.print(prompt);
            out.flush();
            char[] secret = console.readPassword();
            if (secret != null) {
                return new String(secret).trim();
            }
        }
        return readLine(prompt);
    }

    // ------------------------------------------------------------------ typed input

    /**
     * Reads a mandatory text value.
     *
     * @param prompt     the question to print
     * @param fieldName  human readable field name used in the error message
     * @throws NavigationSignal when the user typed {@code 0}
     */
    public String readText(String prompt, String fieldName) {
        while (true) {
            String value = readLine(prompt);
            if (value.equals("0")) {
                throw NavigationSignal.back();
            }
            if (value.isEmpty()) {
                out.println("  ! " + fieldName + " cannot be empty. (0 = back, q = quit)");
                continue;
            }
            return value;
        }
    }

    /**
     * Reads an optional text value.
     *
     * @return the text, or an empty string when the user simply pressed Enter
     */
    public String readOptionalText(String prompt) {
        String value = readLine(prompt);
        if (value.equals("0")) {
            throw NavigationSignal.back();
        }
        return value;
    }

    /**
     * Reads a whole number inside a range.
     *
     * @throws NavigationSignal when the user typed {@code 0}
     */
    public int readNumber(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            if (value.equals("0")) {
                throw NavigationSignal.back();
            }
            try {
                int number = Integer.parseInt(value);
                if (number < min || number > max) {
                    out.printf("  ! Please enter a whole number between %d and %d.%n", min, max);
                    continue;
                }
                return number;
            } catch (NumberFormatException notANumber) {
                out.println("  ! \"" + value + "\" is not a whole number.");
            }
        }
    }

    /**
     * Reads an amount of money inside a range.
     *
     * @throws NavigationSignal when the user typed {@code 0}
     */
    public double readAmount(String prompt, double min, double max) {
        while (true) {
            String value = readLine(prompt);
            if (value.equals("0")) {
                throw NavigationSignal.back();
            }
            try {
                double amount = Double.parseDouble(value);
                if (amount < min || amount > max) {
                    out.printf("  ! Please enter an amount between %.2f and %.2f.%n", min, max);
                    continue;
                }
                return amount;
            } catch (NumberFormatException notANumber) {
                out.println("  ! \"" + value + "\" is not a valid amount.");
            }
        }
    }

    /**
     * Reads a date.
     *
     * <p>Accepted forms: {@code yyyy-MM-dd}, {@code today}, {@code tomorrow}, or a signed
     * day offset such as {@code +3} / {@code -1}. The shortcuts matter in practice because
     * the front desk almost always books relative to today.</p>
     *
     * @throws NavigationSignal when the user typed {@code 0}
     */
    public LocalDate readDate(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.equals("0")) {
                throw NavigationSignal.back();
            }
            if (value.isEmpty()) {
                out.println("  ! Please enter a date as yyyy-MM-dd "
                        + "(or today / tomorrow / +3 / -1).");
                continue;
            }
            LocalDate resolved = resolveDate(value);
            if (resolved != null) {
                return resolved;
            }
            out.println("  ! \"" + value + "\" is not a date. Use yyyy-MM-dd, "
                    + "today, tomorrow or a signed offset such as +3.");
        }
    }

    private static LocalDate resolveDate(String value) {
        String normalised = value.toLowerCase();
        if (normalised.equals("today")) {
            return LocalDate.now();
        }
        if (normalised.equals("tomorrow")) {
            return LocalDate.now().plusDays(1);
        }
        if (normalised.matches("[+-]\\d{1,3}")) {
            return LocalDate.now().plusDays(Long.parseLong(value));
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException notADate) {
            return null;
        }
    }

    /**
     * Reads a menu selection; {@code 0} is an ordinary value here because every menu
     * offers it as "back".
     */
    public int readMenuChoice(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number < min || number > max) {
                    out.printf("  ! Please enter a number between %d and %d "
                            + "(0 = back, q = quit).%n", min, max);
                    continue;
                }
                return number;
            } catch (NumberFormatException notANumber) {
                out.println("  ! \"" + value + "\" is not a menu option "
                        + "(0 = back, q = quit).");
            }
        }
    }

    /**
     * Reads a yes/no answer.
     *
     * @return {@code true} for y / yes
     */
    public boolean readConfirmation(String prompt) {
        while (true) {
            String value = readLine(prompt).toLowerCase();
            if (value.equals("0")) {
                throw NavigationSignal.back();
            }
            if (value.equals("y") || value.equals("yes")) {
                return true;
            }
            if (value.equals("n") || value.equals("no") || value.isEmpty()) {
                return false;
            }
            out.println("  ! Please answer y or n.");
        }
    }

    /**
     * Waits for the user before the next screen is drawn.
     */
    public void pressEnter(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            reader.readLine();
        } catch (IOException ignored) {
            throw NavigationSignal.quit();
        }
    }
}
