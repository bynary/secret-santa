package com.family.secretsanta.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** A rounded, glossy, fully custom-painted button (looks the same under Aqua or any other look and feel). */
public class FestiveButton extends JButton {
    private final Color base;
    private boolean hover;
    private boolean selected;

    public FestiveButton(String text, Color base) {
        super(text);
        this.base = base;
        setFont(Theme.ui(Font.BOLD, 14f));
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    public static FestiveButton red(String t) { return new FestiveButton(t, Theme.CRANBERRY); }
    public static FestiveButton green(String t) { return new FestiveButton(t, Theme.HOLLY); }
    public static FestiveButton gold(String t) {
        FestiveButton b = new FestiveButton(t, new Color(0xC9931E));
        return b;
    }

    /** Used for the navigation "tabs". */
    public void setSelectedTab(boolean s) { selected = s; repaint(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color c = !isEnabled() ? new Color(0x9A9A9A)
                : getModel().isPressed() ? base.darker()
                : (hover || selected) ? brighten(base) : base;
        var shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 3, h - 3, h - 3);
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new RoundRectangle2D.Float(1, 3, w - 2, h - 3, h - 3, h - 3));
        g.setPaint(new GradientPaint(0, 0, brighten(c), 0, h, c.darker()));
        g.fill(shape);
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new RoundRectangle2D.Float(4, 3, w - 8, (h - 3) / 2f - 1, h / 2f, h / 2f));
        if (selected) {
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(Theme.GOLD);
            g.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 5, h - 5, h - 5));
        }
        g.dispose();
        super.paintComponent(g0);
    }

    private static Color brighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 28), Math.min(255, c.getGreen() + 28), Math.min(255, c.getBlue() + 28));
    }
}
