package com.cjlu.hotel.gui;

import com.cjlu.hotel.gui.components.RoundedButton;
import com.cjlu.hotel.gui.components.RoundedPanel;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * The single source of the window's visual language: colours, fonts and the small factory
 * methods every screen uses to build its widgets.
 *
 * <p>Keeping this in one class is what makes the eight screens look like one application
 * instead of eight dialogs written by eight people. It also means a change such as "make
 * the primary action gold" is a one-line edit, not a search across the code base.</p>
 */
public final class UiTheme {

    /** Deep navy of the header and the navigation rail. */
    public static final Color NAVY = new Color(0x1E3A5F);
    /** Slightly lighter navy used for hover states on the rail. */
    public static final Color NAVY_LIGHT = new Color(0x2B4E7A);
    /** Gold accent, used for the primary action and the brand mark. */
    public static final Color GOLD = new Color(0xC9A227);
    /** Window background behind the cards. */
    public static final Color BACKGROUND = new Color(0xF2F5F8);
    /** Card / table background. */
    public static final Color CARD = Color.WHITE;
    /** Main text colour. */
    public static final Color TEXT = new Color(0x1B2A38);
    /** Secondary text colour. */
    public static final Color MUTED = new Color(0x6F7F90);
    /** Hairline border around cards and fields. */
    public static final Color BORDER = new Color(0xDBE3EB);
    /** Alternating table row tint. */
    public static final Color ROW_ALT = new Color(0xF7F9FB);
    /** Positive / settled colour. */
    public static final Color SUCCESS = new Color(0x2F7D5A);
    /** Destructive action and error colour. */
    public static final Color DANGER = new Color(0xB4453B);
    /** Warning colour (outstanding balance, out of service). */
    public static final Color WARNING = new Color(0xB07514);
    /** Very light navy used for the selected navigation entry. */
    public static final Color NAVY_SELECTED = new Color(0x35597F);

    /** Font family shared by every widget, chosen from what the machine actually has. */
    public static final String FONT_FAMILY = pickFontFamily();

    private UiTheme() {
        // utility class: no instances
    }

    private static String pickFontFamily() {
        String[] preferred = {"Segoe UI", "Microsoft YaHei UI", "Microsoft YaHei", "Dialog"};
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String family : preferred) {
            if (available.contains(family)) {
                return family;
            }
        }
        return Font.SANS_SERIF;
    }

    /**
     * Installs the fonts and a few defaults before the first window is created.
     */
    public static void install() {
        Font base = new Font(FONT_FAMILY, Font.PLAIN, 13);
        String[] keys = {"Label.font", "Button.font", "TextField.font", "TextArea.font",
                "ComboBox.font", "Spinner.font", "CheckBox.font", "RadioButton.font",
                "Table.font", "TableHeader.font", "TabbedPane.font", "Menu.font",
                "MenuItem.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "TitledBorder.font", "List.font"};
        for (String key : keys) {
            UIManager.put(key, base);
        }
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Table.selectionBackground", new Color(0xDCE9F6));
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("ComboBox.selectionBackground", new Color(0xDCE9F6));
        UIManager.put("ComboBox.selectionForeground", TEXT);
        // Keep Swing dialog buttons in English so Segoe UI never renders tofu boxes on non-English OS
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.cancelButtonText", "Cancel");
        UIManager.put("OptionPane.yesButtonText", "Yes");
        UIManager.put("OptionPane.noButtonText", "No");
    }

    // ------------------------------------------------------------------ typography

    public static JLabel pageTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 22));
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 15));
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel value(String text, Color colour) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 24));
        label.setForeground(colour);
        return label;
    }

    // ------------------------------------------------------------------ widgets

    public static RoundedButton primaryButton(String text) {
        return button(text, GOLD, new Color(0xD8B23F), Color.WHITE);
    }

    public static RoundedButton secondaryButton(String text) {
        return button(text, new Color(0xE8EDF3), new Color(0xDCE4EC), TEXT);
    }

    public static RoundedButton dangerButton(String text) {
        return button(text, new Color(0xF7E6E4), new Color(0xF0D5D2), DANGER);
    }

    public static RoundedButton navButton(String text) {
        RoundedButton button = new RoundedButton(text, NAVY, NAVY_LIGHT, Color.WHITE, 8);
        button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        button.setFont(new Font(FONT_FAMILY, Font.PLAIN, 14));
        button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return button;
    }

    private static RoundedButton button(String text, Color fill, Color hover, Color foreground) {
        RoundedButton button = new RoundedButton(text, fill, hover, foreground, 10);
        button.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        button.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return button;
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        return field;
    }

    public static RoundedPanel card() {
        RoundedPanel panel = new RoundedPanel(new BorderLayout(), 12, CARD, BORDER);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        return panel;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(CARD);
        return pane;
    }

    /**
     * Applies the shared table styling: roomy rows, no vertical grid, a quiet header and
     * single-row selection.
     */
    public static JTable table() {
        JTable table = new JTable();
        table.setRowHeight(30);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(CARD);
        table.setSelectionBackground(new Color(0xDCE9F6));
        table.setSelectionForeground(TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(0xF4F7FA));
        header.setForeground(MUTED);
        header.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);

        // Without this the last character of one cell and the first of the next touch, which
        // makes two numbers in adjacent columns read as one (7 | 1,764.00 -> 71,764.00).
        javax.swing.table.DefaultTableCellRenderer padded =
                new javax.swing.table.DefaultTableCellRenderer() {
                    private static final long serialVersionUID = 1L;

                    @Override
                    public java.awt.Component getTableCellRendererComponent(JTable source,
                            Object value, boolean selected, boolean focus, int row, int column) {
                        super.getTableCellRendererComponent(source, value, selected, focus,
                                row, column);
                        setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                        return this;
                    }
                };
        table.setDefaultRenderer(Object.class, padded);
        table.setDefaultRenderer(String.class, padded);
        return table;
    }

    /**
     * Gives every column a sensible width. Called after the model is installed.
     */
    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
        }
    }

    public static JComponent padded(JComponent component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return component;
    }

    public static Insets insets(int size) {
        return new Insets(size, size, size, size);
    }
}
