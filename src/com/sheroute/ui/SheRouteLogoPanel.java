package com.sheroute.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Custom Swing Graphics2D component rendering the SheRoute pin logo and wordmark.
 */
public class SheRouteLogoPanel extends JPanel {
    private final boolean darkBackground;
    private final boolean showTagline;

    public SheRouteLogoPanel(boolean darkBackground, boolean showTagline) {
        this.darkBackground = darkBackground;
        this.showTagline = showTagline;
        setOpaque(false);
        setPreferredSize(new Dimension(210, showTagline ? 54 : 44));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw pin icon (scaled to 38x38)
        int ox = 4;
        int oy = 4;
        double s = 38.0 / 64.0;

        Path2D pin = new Path2D.Double();
        pin.moveTo(ox + 32 * s, oy + 4 * s);
        pin.curveTo(ox + 18.745 * s, oy + 4 * s, ox + 8 * s, oy + 14.745 * s, ox + 8 * s, oy + 28 * s);
        pin.curveTo(ox + 8 * s, oy + 44.5 * s, ox + 32 * s, oy + 60 * s, ox + 32 * s, oy + 60 * s);
        pin.curveTo(ox + 32 * s, oy + 60 * s, ox + 56 * s, oy + 44.5 * s, ox + 56 * s, oy + 28 * s);
        pin.curveTo(ox + 56 * s, oy + 14.745 * s, ox + 45.255 * s, oy + 4 * s, ox + 32 * s, oy + 4 * s);
        pin.closePath();

        GradientPaint gp = new GradientPaint(
                ox, oy, Theme.PRIMARY,
                ox + 38f, oy + 38f, Theme.ACCENT
        );
        g2.setPaint(gp);
        g2.fill(pin);

        // Inner translucent circle
        g2.setColor(new Color(255, 255, 255, 50));
        double r = 14 * s;
        g2.fill(new Ellipse2D.Double(ox + 32 * s - r, oy + 27 * s - r, r * 2, r * 2));

        // White 'S' inside pin
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 17));
        g2.drawString("S", ox + 14, oy + 22);

        // Wordmark: She + Route
        int textX = ox + 46;
        g2.setFont(new Font("Segoe UI", Font.BOLD, 21));
        g2.setColor(darkBackground ? Color.WHITE : Theme.PRIMARY);
        g2.drawString("She", textX, oy + 21);
        int sheW = g2.getFontMetrics().stringWidth("She");

        g2.setColor(Theme.ACCENT);
        g2.drawString("Route", textX + sheW, oy + 21);

        if (showTagline) {
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g2.setColor(darkBackground ? new Color(0xE9, 0xD8, 0xF5) : Theme.TEXT_MUTED);
            g2.drawString("Safety-Aware Route Finder", textX, oy + 37);
        }

        g2.dispose();
    }
}
