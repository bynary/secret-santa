package com.family.secretsanta.ui;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Hand-drawn holiday ornaments (no emoji fonts needed) plus the app icon. */
public final class Decorations {
    private Decorations() { }

    public static void tree(Graphics2D g, double cx, double baseY, double h) {
        double w = h * 0.72;
        g.setColor(new Color(0x5A3A1E));
        g.fill(new Rectangle2D.Double(cx - h * 0.06, baseY - h * 0.12, h * 0.12, h * 0.12));
        Color[] greens = {new Color(0x145A32), new Color(0x1B6B45), new Color(0x22824F)};
        for (int i = 0; i < 3; i++) {
            double tierBase = baseY - h * 0.1 - i * h * 0.24;
            double tw = w * (1 - i * 0.25);
            Path2D p = new Path2D.Double();
            p.moveTo(cx - tw / 2, tierBase);
            p.lineTo(cx + tw / 2, tierBase);
            p.lineTo(cx, tierBase - h * 0.42);
            p.closePath();
            g.setColor(greens[i]);
            g.fill(p);
        }
        Color[] baubles = {Theme.CRANBERRY, Theme.GOLD, new Color(0x3B82C4), Color.WHITE};
        double[][] spots = {{-0.22, 0.18}, {0.18, 0.22}, {-0.05, 0.36}, {0.12, 0.45}, {-0.13, 0.55}, {0.02, 0.62}};
        for (int i = 0; i < spots.length; i++) {
            g.setColor(baubles[i % baubles.length]);
            double r = h * 0.035;
            g.fill(new Ellipse2D.Double(cx + spots[i][0] * w - r, baseY - spots[i][1] * h - r, r * 2, r * 2));
        }
        star(g, cx, baseY - h * 0.92, h * 0.08, Theme.GOLD);
    }

    public static void star(Graphics2D g, double cx, double cy, double r, Color c) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            double rr = i % 2 == 0 ? r : r * 0.45;
            double x = cx + Math.cos(a) * rr, y = cy + Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        g.setColor(c);
        g.fill(p);
    }

    public static void gift(Graphics2D g, double x, double y, double s, Color box, Color ribbon) {
        double lidH = s * 0.22;
        g.setColor(box.darker());
        g.fill(new RoundRectangle2D.Double(x + s * 0.06, y + lidH, s * 0.88, s * 0.78 - lidH + s * 0.22, s * 0.06, s * 0.06));
        g.setColor(box);
        g.fill(new RoundRectangle2D.Double(x, y + s * 0.12, s, lidH, s * 0.06, s * 0.06));
        g.setColor(ribbon);
        g.fill(new Rectangle2D.Double(x + s * 0.43, y + s * 0.12, s * 0.14, s * 0.88));
        // bow
        g.setStroke(new BasicStroke((float) (s * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(x + s * 0.22, y - s * 0.04, s * 0.26, s * 0.18));
        g.draw(new Ellipse2D.Double(x + s * 0.52, y - s * 0.04, s * 0.26, s * 0.18));
        g.fill(new Ellipse2D.Double(x + s * 0.44, y + s * 0.04, s * 0.12, s * 0.12));
    }

    public static void snowflake(Graphics2D g, double cx, double cy, double r) {
        g.setStroke(new BasicStroke((float) Math.max(1, r * 0.14), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            double ex = cx + Math.cos(a) * r, ey = cy + Math.sin(a) * r;
            g.draw(new Line2D.Double(cx, cy, ex, ey));
            double bx = cx + Math.cos(a) * r * 0.6, by = cy + Math.sin(a) * r * 0.6;
            for (int s = -1; s <= 1; s += 2) {
                double ba = a + s * Math.PI / 4;
                g.draw(new Line2D.Double(bx, by, bx + Math.cos(ba) * r * 0.3, by + Math.sin(ba) * r * 0.3));
            }
        }
    }

    /** The small gift shown in the macOS menu bar, at 1x and 2x (Retina). */
    public static Image menuBarIcon() {
        return new java.awt.image.BaseMultiResolutionImage(menuBarGift(18), menuBarGift(36));
    }

    private static BufferedImage menuBarGift(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gift(g, size * 0.08, size * 0.14, size * 0.84, Theme.CRANBERRY, Theme.GOLD);
        g.dispose();
        return img;
    }

    /** The application / Dock icon. */
    public static BufferedImage icon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double m = size * 0.09, s = size - 2 * m;
        RoundRectangle2D bg = new RoundRectangle2D.Double(m, m, s, s, s * 0.45, s * 0.45);
        g.setPaint(new GradientPaint(0, (float) m, Theme.HOLLY, 0, (float) (m + s), Theme.PINE_DEEP));
        g.fill(bg);
        g.setClip(bg);
        g.setColor(new Color(255, 255, 255, 230));
        g.fill(new Ellipse2D.Double(m - s * 0.2, m + s * 0.78, s * 1.4, s * 0.6));
        g.setColor(new Color(255, 255, 255, 200));
        double[][] flakes = {{0.18, 0.2, 0.05}, {0.8, 0.16, 0.06}, {0.86, 0.5, 0.04}, {0.13, 0.55, 0.035}};
        for (double[] f : flakes) snowflake(g, m + s * f[0], m + s * f[1], s * f[2]);
        gift(g, m + s * 0.24, m + s * 0.3, s * 0.52, Theme.CRANBERRY, Theme.GOLD);
        g.setClip(null);
        g.setStroke(new BasicStroke((float) (size * 0.012)));
        g.setColor(Theme.GOLD);
        g.draw(bg);
        g.dispose();
        return img;
    }
}
