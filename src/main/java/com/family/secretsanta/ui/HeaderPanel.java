package com.family.secretsanta.ui;

import com.family.secretsanta.core.Season;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.QuadCurve2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Twinkling string of lights, the title, and a Christmas countdown. */
public class HeaderPanel extends JComponent {
    private static final Color[] BULBS = {
            new Color(0xFF3B3B), new Color(0xFFD23F), new Color(0x3BD16F), new Color(0x4FA3FF), new Color(0xFF7AD9)};

    public HeaderPanel() { setPreferredSize(new Dimension(900, 150)); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        double t = System.nanoTime() / 1e9;

        // string of lights
        int span = 90;
        g.setStroke(new BasicStroke(2f));
        int bulb = 0;
        for (int x = -span / 2; x < w + span; x += span) {
            g.setColor(new Color(0x2C2C2C));
            g.draw(new QuadCurve2D.Double(x, 8, x + span / 2.0, 34, x + span, 8));
            for (double frac : new double[]{0.28, 0.72}) {
                double bx = x + span * frac;
                double by = 8 + 26 * 4 * frac * (1 - frac) + 6;
                Color c = BULBS[bulb % BULBS.length];
                double glow = 0.55 + 0.45 * Math.sin(t * 2.2 + bulb * 1.7);
                g.setPaint(new RadialGradientPaint(new Point.Double(bx, by + 6), 18f, new float[]{0f, 1f},
                        new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (150 * glow)),
                                new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
                g.fill(new Ellipse2D.Double(bx - 18, by - 12, 36, 36));
                g.setColor(new Color(0x444444));
                g.fillRect((int) bx - 3, (int) by - 4, 6, 6);
                g.setColor(c);
                g.fill(new Ellipse2D.Double(bx - 5, by, 10, 14));
                bulb++;
            }
        }

        // title
        String title = "Family Secret Santa";
        Font f = Theme.script(54f);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        int tx = (w - fm.stringWidth(title)) / 2, ty = 98;
        g.setColor(new Color(0, 0, 0, 120));
        g.drawString(title, tx + 3, ty + 3);
        g.setPaint(new GradientPaint(0, ty - 40, new Color(0xFFE9A8), 0, ty, Theme.GOLD));
        g.drawString(title, tx, ty);
        Decorations.gift((Graphics2D) g, tx - 70, 54, 46, Theme.CRANBERRY, Theme.GOLD);
        Decorations.tree(g, tx + fm.stringWidth(title) + 45, 104, 62);

        // countdown
        LocalDate today = LocalDate.now();
        long days = Season.daysUntilChristmas(today);
        String sub = (days == 0 ? "Merry Christmas!" : days + (days == 1 ? " sleep" : " sleeps") + " until Christmas")
                + "     •     names go out " + Season.nextDelivery(today).format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
        if (Season.inDeliveryWindow(today)) sub = days + (days == 1 ? " sleep" : " sleeps") + " until Christmas     •     it's Secret Santa season!";
        g.setFont(Theme.ui(Font.BOLD, 14f));
        fm = g.getFontMetrics();
        g.setColor(new Color(0xF4EBD0));
        g.drawString(sub, (w - fm.stringWidth(sub)) / 2, 132);
        g.dispose();
    }
}
