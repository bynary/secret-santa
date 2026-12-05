package com.family.secretsanta.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

/** Colors, fonts and small factory helpers for the holiday look. */
public final class Theme {
    public static final Color PINE = new Color(0x0F3D2E);
    public static final Color PINE_DEEP = new Color(0x07251B);
    public static final Color HOLLY = new Color(0x1B6B45);
    public static final Color CRANBERRY = new Color(0xB3202A);
    public static final Color GOLD = new Color(0xE8B53B);
    public static final Color CREAM = new Color(0xFFFDF7);
    public static final Color INK = new Color(0x2B2B2B);
    public static final Color MUTED = new Color(0x6B6B6B);
    public static final Color ROW_ALT = new Color(0xF3F8F1);
    public static final Color SELECT = new Color(0xF9DCDC);

    private Theme() { }

    private static Font scriptBase;

    /** A decorative script face if the Mac has one, otherwise a bold italic serif. */
    public static Font script(float size) {
        if (scriptBase == null) {
            String[] wanted = {"Snell Roundhand", "Apple Chancery", "Zapfino", "URW Chancery L", "Z003"};
            java.util.Set<String> have = java.util.Set.of(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            scriptBase = new Font(Font.SERIF, Font.BOLD | Font.ITALIC, 12);
            for (String w : wanted) {
                if (have.contains(w)) { scriptBase = new Font(w, Font.BOLD, 12); break; }
            }
        }
        return scriptBase.deriveFont(size);
    }

    public static Font ui(int style, float size) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        return base.deriveFont(style, size);
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(script(30f));
        l.setForeground(CRANBERRY);
        return l;
    }

    public static JLabel note(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ui(Font.PLAIN, 13f));
        l.setForeground(MUTED);
        return l;
    }

    /** Gives a table the candy-striped festive treatment. */
    public static void styleTable(JTable t) {
        t.setRowHeight(32);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFont(ui(Font.PLAIN, 14f));
        t.setSelectionBackground(SELECT);
        t.setSelectionForeground(INK);
        t.setFillsViewportHeight(true);
        t.setBackground(CREAM);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 34));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, v, false, false, r, c);
                l.setOpaque(true);
                l.setBackground(CRANBERRY);
                l.setForeground(Color.WHITE);
                l.setFont(ui(Font.BOLD, 13f));
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 3, 0, GOLD), new EmptyBorder(0, 10, 0, 10)));
                return l;
            }
        });
        DefaultTableCellRenderer cells = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, v, s, false, r, c);
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!s) l.setBackground(r % 2 == 0 ? CREAM : ROW_ALT);
                return l;
            }
        };
        t.setDefaultRenderer(Object.class, cells);
        t.setDefaultRenderer(String.class, cells);
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xD8C9A3)));
        sp.getViewport().setBackground(CREAM);
        return sp;
    }

    public static JPanel row(int align, Component... cs) {
        JPanel p = new JPanel(new FlowLayout(align, 8, 0));
        p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }
}
