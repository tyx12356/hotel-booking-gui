package com.cjlu.hotel.gui.components;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * A flat button with rounded corners, a hover state and an optional "active" state.
 *
 * <p>The default Swing buttons look dated and differ between platforms; painting the
 * background here keeps the primary, secondary and destructive actions visually distinct
 * and identical on every machine. The active state is what marks the current entry in the
 * navigation rail.</p>
 */
public class RoundedButton extends JButton {

    private static final long serialVersionUID = 1L;

    private final Color fill;
    private final Color hover;
    private final int radius;

    private Color activeFill;
    private boolean active;
    private boolean hovering;

    public RoundedButton(String text, Color fill, Color hover, Color foreground, int radius) {
        super(text);
        this.fill = fill;
        this.hover = hover;
        this.radius = radius;
        setForeground(foreground);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent event) {
                hovering = false;
                repaint();
            }
        });
    }

    /**
     * @param colour the background painted while the button is active, or {@code null}
     */
    public void setActiveFill(Color colour) {
        this.activeFill = colour;
    }

    /**
     * Marks this button as the current navigation entry.
     */
    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color background;
        if (!isEnabled()) {
            background = new Color(0xE2E7EC);
        } else if (active && activeFill != null) {
            background = activeFill;
        } else {
            background = hovering ? hover : fill;
        }
        g2.setColor(background);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();
        super.paintComponent(graphics);
    }
}
