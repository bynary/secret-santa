package com.family.secretsanta.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A cream "gift tag" card with a candy-cane top stripe, drawn over the snowy background. */
public class Card extends JPanel {
    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(26, 24, 20, 24));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new RoundRectangle2D.Float(4, 6, w - 6, h - 6, 22, 22));
        RoundRectangle2D card = new RoundRectangle2D.Float(0, 0, w - 4, h - 6, 22, 22);
        g.setColor(new Color(255, 253, 247, 246));
        g.fill(card);
        // candy-cane stripe along the top edge
        Shape oldClip = g.getClip();
        g.clip(card);
        g.clipRect(0, 0, w, 10);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, 10);
        g.setColor(Theme.CRANBERRY);
        for (int x = -20; x < w + 20; x += 20) {
            g.fillPolygon(new int[]{x, x + 10, x + 20, x + 10}, new int[]{10, 10, 0, 0}, 4);
        }
        g.setClip(oldClip);
        g.setStroke(new BasicStroke(2f));
        g.setColor(Theme.GOLD);
        g.draw(card);
        g.dispose();
    }
}
