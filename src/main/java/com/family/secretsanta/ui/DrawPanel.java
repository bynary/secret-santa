package com.family.secretsanta.ui;

import com.family.secretsanta.core.Matcher;
import com.family.secretsanta.core.Season;
import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** This year's draw: draw / redraw, peek (organizer), and send. */
public class DrawPanel extends Card {
    private static final String HIDDEN = "★  it's a secret  ★";
    private final AppContext ctx;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JLabel status = Theme.note("");
    private final JToggleButton peek = new JToggleButton("Peek (organizer only)");
    private final FestiveButton drawBtn = FestiveButton.green("Draw names");
    private final FestiveButton sendBtn = FestiveButton.red("Send to everyone not yet told");
    private final FestiveButton resendBtn = FestiveButton.gold("Resend to selected");
    private final JLabel heading;
    private final int year = LocalDate.now().getYear();

    public DrawPanel(AppContext ctx) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        heading = Theme.heading(year + " Draw");
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(status, BorderLayout.CENTER);
        peek.setOpaque(false);
        peek.addActionListener(e -> model.fireTableDataChanged());
        top.add(peek, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        Theme.styleTable(table);
        add(Theme.scroll(table), BorderLayout.CENTER);

        drawBtn.addActionListener(e -> doDraw());
        sendBtn.addActionListener(e -> {
            Draw d = ctx.data().draw(year);
            Sender.send(ctx, d, id -> !d.isNotified(id));
        });
        resendBtn.addActionListener(e -> resendSelected());
        add(Theme.row(FlowLayout.LEFT, drawBtn, sendBtn, resendBtn), BorderLayout.SOUTH);
    }

    public void refresh() {
        Draw d = ctx.data().draw(year);
        LocalDate nov1 = Season.deliveryDate(year);
        String when = nov1.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"));
        if (d == null) {
            status.setText("<html>Names haven't been drawn yet. If automatic delivery is on, the elves draw and "
                    + "message everyone on <b>" + when + "</b>.<br>You can also draw now and send whenever you like.</html>");
            drawBtn.setText("Draw names");
        } else {
            long told = d.getNotified().size();
            status.setText("<html>Drawn " + pretty(d.getDrawnAt()) + " for " + d.getPairs().size() + " people. "
                    + "<b>" + told + " of " + d.getPairs().size() + "</b> have received their assignment."
                    + (told == 0 && LocalDate.now().isBefore(nov1) ? " Automatic delivery: " + when + "." : "")
                    + "</html>");
            drawBtn.setText("Redraw");
        }
        sendBtn.setEnabled(d != null && !d.allNotified());
        resendBtn.setEnabled(d != null);
        model.fireTableDataChanged();
    }

    private void doDraw() {
        AppData data = ctx.data();
        Draw existing = data.draw(year);
        if (existing != null) {
            String warn = existing.anyNotified()
                    ? "Some people have ALREADY been told who they have.\nRedrawing means you'll need to send everyone new assignments.\n\nRedraw anyway?"
                    : "Throw out the current draw and pick new names?";
            if (JOptionPane.showConfirmDialog(ctx.window(), warn, "Redraw", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        }
        List<Draw> history = new ArrayList<>(data.getDraws().values());
        history.remove(existing);
        int lookback = data.getSettings().getHistoryYears();
        while (true) {
            try {
                Map<String, String> pairs = Matcher.draw(data.activeMembers(), history, year, lookback, new SecureRandom());
                data.getDraws().put(year, new Draw(year, pairs, LocalDateTime.now().withNano(0).toString()));
                ctx.saveAndRefresh();
                JOptionPane.showMessageDialog(ctx.window(), "Names are in the hat! " + pairs.size()
                        + " assignments made.\nNo spouses matched, and nobody repeats a match from the last "
                        + lookback + " year(s).", "Drawn!", JOptionPane.INFORMATION_MESSAGE);
                return;
            } catch (Matcher.NoValidMatchException ex) {
                if (lookback <= 0 || data.activeMembers().size() < 3) {
                    JOptionPane.showMessageDialog(ctx.window(), ex.getMessage(), "Can't draw names", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                int r = JOptionPane.showConfirmDialog(ctx.window(), ex.getMessage()
                        + "\n\nTry again avoiding repeats from only the last " + (lookback - 1) + " year(s)?",
                        "Can't draw names", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (r != JOptionPane.YES_OPTION) return;
                lookback--;
            }
        }
    }

    private void resendSelected() {
        Draw d = ctx.data().draw(year);
        int[] rows = table.getSelectedRows();
        if (d == null || rows.length == 0) {
            JOptionPane.showMessageDialog(ctx.window(), "Select one or more people in the list first.");
            return;
        }
        List<String> keys = new ArrayList<>(d.getPairs().keySet());
        List<String> ids = new ArrayList<>();
        for (int r : rows) ids.add(keys.get(r));
        Sender.send(ctx, d, ids::contains);
    }

    static String pretty(String iso) {
        try {
            return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a"));
        } catch (Exception e) {
            return iso == null ? "" : iso;
        }
    }

    private class Model extends AbstractTableModel {
        private final String[] cols = {"Secret Santa", "Buys a gift for", "Told?"};
        private Draw draw() { return ctx.data().draw(year); }
        @Override public int getRowCount() { return draw() == null ? 0 : draw().getPairs().size(); }
        @Override public int getColumnCount() { return 3; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Object getValueAt(int r, int c) {
            Draw d = draw();
            String giver = new ArrayList<>(d.getPairs().keySet()).get(r);
            return switch (c) {
                case 0 -> ctx.data().nameOf(giver);
                case 1 -> peek.isSelected() ? ctx.data().nameOf(d.getPairs().get(giver)) : HIDDEN;
                default -> d.isNotified(giver) ? "✔ " + d.getNotified().get(giver).replace('T', ' ') : "not yet";
            };
        }
    }
}
