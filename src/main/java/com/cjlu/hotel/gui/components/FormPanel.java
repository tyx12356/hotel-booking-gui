package com.cjlu.hotel.gui.components;

import com.cjlu.hotel.gui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * A label-above-field form used by every dialog.
 *
 * <p>Building the same {@link GridBagConstraints} in eight dialogs is how forms end up
 * misaligned; this class owns the alignment once. Labels sit in a fixed left column so the
 * colon-free captions line up, and fields share one height.</p>
 */
public final class FormPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int FIELD_HEIGHT = 32;
    private static final int FIELD_WIDTH = 240;

    private int row;

    public FormPanel() {
        super(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 2, 2, 2));
    }

    /**
     * Adds one label / field pair.
     */
    public FormPanel addRow(String label, JComponent field) {
        GridBagConstraints caption = new GridBagConstraints();
        caption.gridx = 0;
        caption.gridy = row;
        caption.anchor = GridBagConstraints.WEST;
        caption.insets = new Insets(0, 0, 10, 16);
        add(UiTheme.fieldLabel(label), caption);

        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.fill = GridBagConstraints.HORIZONTAL;
        input.insets = new Insets(0, 0, 10, 0);
        field.setPreferredSize(new Dimension(FIELD_WIDTH, FIELD_HEIGHT));
        field.setMinimumSize(new Dimension(FIELD_WIDTH, FIELD_HEIGHT));
        add(field, input);
        row++;
        return this;
    }

    /**
     * Adds a component that spans both columns, used for hints and error labels.
     */
    public FormPanel addFullWidth(JComponent component) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 8, 0);
        add(component, constraints);
        row++;
        return this;
    }

    /**
     * @return this panel, narrowed to a comfortable dialog width
     */
    public FormPanel withPreferredWidth(int width) {
        setPreferredSize(new Dimension(width, getPreferredSize().height));
        return this;
    }
}
