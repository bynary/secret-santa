package com.family.secretsanta.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Deep-pine night sky with gently falling snow and snowy hills; hosts the whole window. */
public class SnowPanel extends JPanel {
    private static final class Flake { double x, y, r, speed, phase; }

    private final List<Flake> flakes = new ArrayList<>();
    private final Random rnd = new Random();
    private final Timer timer;

    public SnowPanel(LayoutManager layout) {
        super(layout);
        setOpaque(true);
        for (int i = 0; i < 140; i++) flakes.add(newFlake(true));
        timer = new Timer(40, e -> { step(); repaint(); });
        // Only animate while the window is on screen, so the app idles quietly in the menu bar.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) timer.start(); else timer.stop();
            }
        });
    }

    private Flake newFlake(boolean anywhere) {
        Flake f = new Flake();
        f.x = rnd.nextDouble();
        f.y = anywhere ? rnd.nextDouble() : -0.02;
        f.r = 1.2 + rnd.nextDouble() * 2.8;
        f.speed = 0.0007 + f.r * 0.0004;
        f.phase = rnd.nextDouble() * Math.PI * 2;
        return f;
    }

    private void step() {
        for (int i = 0; i < flakes.size(); i++) {
            Flake f = flakes.get(i);
            f.y += f.speed;
            f.phase += 0.03;
            f.x += Math.sin(f.phase) * 0.0006;
            if (f.y > 1.02) flakes.set(i, newFlake(false));
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setPaint(new GradientPaint(0, 0, Theme.PINE_DEEP, 0, h, Theme.PINE));
        g.fillRect(0, 0, w, h);

        // distant snowy hills with little trees
        g.setColor(new Color(0xDDE8E3));
        Path2D hill = new Path2D.Double();
        hill.moveTo(0, h);
        hill.lineTo(0, h - 60);
        hill.curveTo(w * 0.25, h - 110, w * 0.45, h - 30, w * 0.7, h - 80);
        hill.curveTo(w * 0.85, h - 110, w * 0.95, h - 70, w, h - 85);
        hill.lineTo(w, h);
        hill.closePath();
        g.fill(hill);
        Decorations.tree(g, w * 0.06, h - 66, 70);
        Decorations.tree(g, w * 0.11, h - 74, 48);
        Decorations.tree(g, w * 0.92, h - 78, 66);
        g.setColor(Color.WHITE);
        g.fillRect(0, h - 40, w, 40);

        for (Flake f : flakes) {
            g.setColor(new Color(255, 255, 255, (int) (110 + f.r * 30)));
            g.fill(new Ellipse2D.Double(f.x * w, f.y * h, f.r * 2, f.r * 2));
        }
        g.dispose();
    }
}
