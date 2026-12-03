package com.cjlu.hotel.gui.components;

import com.cjlu.hotel.exception.ValidationException;
import com.cjlu.hotel.gui.UiTheme;

import javax.swing.JTextField;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * A text field that understands the date shortcuts the front desk actually uses.
 *
 * <p>Typing {@code 2026-10-14} is slow at a busy desk, so besides the ISO form the field
 * accepts {@code today}, {@code tomorrow}, {@code +3} and {@code -1}. The same vocabulary
 * exists in the console edition, and a wrong entry raises a
 * {@link ValidationException} with a message the dialog can show instead of an
 * {@code IllegalArgumentException} from {@code LocalDate.parse}.</p>
 */
public final class DateField extends JTextField {

    private static final long serialVersionUID = 1L;

    public DateField(LocalDate initial) {
        super(initial == null ? "" : initial.toString(), 10);
        setFont(new java.awt.Font(UiTheme.FONT_FAMILY, java.awt.Font.PLAIN, 13));
        setToolTipText("yyyy-MM-dd, or today / tomorrow / +3 / -1");
        setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(6, 9, 6, 9)));
    }

    /**
     * @return the date the user typed
     * @throws ValidationException when the text is not one of the accepted forms
     */
    public LocalDate value() throws ValidationException {
        String text = getText() == null ? "" : getText().trim();
        if (text.isEmpty()) {
            throw new ValidationException("Please enter a date (yyyy-MM-dd, today, tomorrow, +3).");
        }
        String normalised = text.toLowerCase(Locale.ROOT);
        if (normalised.equals("today")) {
            return LocalDate.now();
        }
        if (normalised.equals("tomorrow")) {
            return LocalDate.now().plusDays(1);
        }
        if (normalised.matches("[+-]\\d{1,3}")) {
            return LocalDate.now().plusDays(Long.parseLong(text));
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException notADate) {
            throw new ValidationException("\"" + text + "\" is not a date. "
                    + "Use yyyy-MM-dd, today, tomorrow or +3.");
        }
    }
}
