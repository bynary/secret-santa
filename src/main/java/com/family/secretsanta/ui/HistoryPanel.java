package com.family.secretsanta.ui;

import com.family.secretsanta.model.Draw;
import com.family.secretsanta.model.Member;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/** Past years' matches (used to avoid repeats). Lets you enter years from before you had the app. */
public class HistoryPanel extends Card {
    private final AppContext ctx;
    private final DefaultListModel<Integer> years = new DefaultListModel<>();
    private final JList<Integer> yearList = new JList<>(years);
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JCheckBox show = new JCheckBox("Show names");

    public HistoryPanel(AppContext ctx) {
        super(new BorderLayout(14, 12));
        this.ctx = ctx;
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.heading("Christmases Past"), BorderLayout.NORTH);
        top.add(Theme.note("Matches from recent years are avoided when names are drawn. "
                + "Add earlier years so the elves know who had whom."), BorderLayout.CENTER);
        show.setOpaque(false);
        show.addActionListener(e -> model.fireTableDataChanged());
        top.add(show, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        yearList.setFont(Theme.script(26f));
        yearList.setForeground(Theme.HOLLY);
        yearList.setFixedCellWidth(110);
        yearList.setFixedCellHeight(40);
        yearList.setBackground(Theme.CREAM);
        yearList.setSelectionBackground(Theme.CRANBERRY);
        yearList.setSelectionForeground(Color.WHITE);
        yearList.addListSelectionListener(e -> model.fireTableDataChanged());
        add(Theme.scroll(yearList), BorderLayout.WEST);

        Theme.styleTable(table);
        add(Theme.scroll(table), BorderLayout.CENTER);

        FestiveButton add = FestiveButton.green("Add a past year…");
        FestiveButton del = FestiveButton.red("Delete year");
        add.addActionListener(e -> addPastYear());
        del.addActionListener(e -> deleteYear());
        add(Theme.row(FlowLayout.LEFT, add, del), BorderLayout.SOUTH);
    }

    public void refresh() {
        Integer sel = yearList.getSelectedValue();
        years.clear();
        ctx.data().getDraws().descendingKeySet().forEach(years::addElement);
        if (sel != null && years.contains(sel)) yearList.setSelectedValue(sel, true);
        else if (!years.isEmpty()) yearList.setSelectedIndex(0);
        model.fireTableDataChanged();
    }

    private Draw selectedDraw() {
        Integer y = yearList.getSelectedValue();
        return y == null ? null : ctx.data().draw(y);
    }

    private void deleteYear() {
        Integer y = yearList.getSelectedValue();
        if (y == null) return;
        if (JOptionPane.showConfirmDialog(ctx.window(), "Delete all " + y + " matches from history?", "Delete year",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION) {
            ctx.data().getDraws().remove(y);
            ctx.saveAndRefresh();
        }
    }

    private void addPastYear() {
        List<Member> members = ctx.data().getMembers();
        if (members.size() < 2) {
            JOptionPane.showMessageDialog(ctx.window(), "Add your family members first.");
            return;
        }
        int thisYear = LocalDate.now().getYear();
        JSpinner yearSpin = new JSpinner(new SpinnerNumberModel(thisYear - 1, 1990, thisYear - 1, 1));
        yearSpin.setEditor(new JSpinner.NumberEditor(yearSpin, "#"));
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Year"));
        form.add(yearSpin);
        Map<Member, JComboBox<Object>> picks = new LinkedHashMap<>();
        for (Member giver : members) {
            JComboBox<Object> cb = new JComboBox<>();
            cb.addItem("— didn't take part —");
            members.stream().filter(m -> m != giver).forEach(cb::addItem);
            picks.put(giver, cb);
            form.add(new JLabel(giver.getName() + " gave to"));
            form.add(cb);
        }
        JScrollPane sp = new JScrollPane(form);
        sp.setPreferredSize(new Dimension(460, Math.min(460, 60 + members.size() * 34)));
        sp.setBorder(BorderFactory.createEmptyBorder());
        int r = JOptionPane.showConfirmDialog(ctx.window(), sp, "Add a past year", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        int y = (Integer) yearSpin.getValue();
        Map<String, String> pairs = new LinkedHashMap<>();
        Set<Object> used = new HashSet<>();
        for (var e : picks.entrySet()) {
            Object v = e.getValue().getSelectedItem();
            if (v instanceof Member rec) {
                if (!used.add(rec)) {
                    JOptionPane.showMessageDialog(ctx.window(), rec.getName() + " was picked as a recipient twice.");
                    return;
                }
                pairs.put(e.getKey().getId(), rec.getId());
            }
        }
        if (pairs.isEmpty()) return;
        if (ctx.data().draw(y) != null && JOptionPane.showConfirmDialog(ctx.window(),
                y + " already has matches recorded. Replace them?", "Replace", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        Draw d = new Draw(y, pairs, y + "-12-01T00:00");
        d.setImported(true);
        ctx.data().getDraws().put(y, d);
        ctx.saveAndRefresh();
        yearList.setSelectedValue(y, true);
    }

    private class Model extends AbstractTableModel {
        @Override public int getRowCount() { Draw d = selectedDraw(); return d == null ? 0 : d.getPairs().size(); }
        @Override public int getColumnCount() { return 2; }
        @Override public String getColumnName(int c) { return c == 0 ? "Secret Santa" : "Gave a gift to"; }
        @Override public Object getValueAt(int r, int c) {
            Draw d = selectedDraw();
            String giver = new ArrayList<>(d.getPairs().keySet()).get(r);
            if (c == 0) return ctx.data().nameOf(giver);
            return show.isSelected() ? ctx.data().nameOf(d.getPairs().get(giver)) : "★  hidden  ★";
        }
    }
}
