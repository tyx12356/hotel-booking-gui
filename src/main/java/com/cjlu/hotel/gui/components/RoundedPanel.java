package com.cjlu.hotel.gui.components;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * A panel painted as a rounded card.
 *
 * <p>Every content block of the window (KPI tiles, table containers, the sign-in card) uses
 * this instead of a plain {@link JPanel}, which is what gives the window its consistent
 * card layout without a third-party look-and-feel.</p>
 */
public class RoundedPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final int radius;
    private final Color fill;
    private final Color border;

    public RoundedPanel(LayoutManager layout, int radius, Color fill, Color border) {
        super(layout);
        this.radius = radius;
        this.fill = fill;
        this.border = border;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth() - 1;
        int height = getHeight() - 1;
        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width, height, radius, radius);
        }
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(0, 0, width, height, radius, radius);
        }
        g2.dispose();
        super.paintComponent(graphics);
    }
}
