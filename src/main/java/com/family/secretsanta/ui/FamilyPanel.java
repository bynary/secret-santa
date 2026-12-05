package com.family.secretsanta.ui;

import com.family.secretsanta.core.NotificationService;
import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Member;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** CRUD for family members. */
public class FamilyPanel extends Card {
    private final AppContext ctx;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JLabel summary = Theme.note("");

    public FamilyPanel(AppContext ctx) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.heading("The Nice List"), BorderLayout.WEST);
        top.add(summary, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(60);
        table.setAutoCreateRowSorter(true);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) edit(); }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        FestiveButton add = FestiveButton.green("Add member");
        FestiveButton edit = FestiveButton.gold("Edit");
        FestiveButton del = FestiveButton.red("Remove");
        FestiveButton test = new FestiveButton("Send test message to selected", new Color(0x3B6FB0));
        test.setToolTipText("Sends a pretend assignment to only the people you've selected");
        test.addActionListener(e -> sendTest());
        add.addActionListener(e -> add());
        edit.addActionListener(e -> edit());
        del.addActionListener(e -> delete());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(Theme.row(FlowLayout.LEFT, add, edit, del), BorderLayout.WEST);
        bottom.add(Theme.row(FlowLayout.RIGHT, test), BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.fireTableDataChanged();
        AppData d = ctx.data();
        long couples = d.getMembers().stream().filter(m -> m.getSpouseId() != null).count() / 2;
        summary.setText(d.getMembers().size() + " family members  •  " + d.activeMembers().size()
                + " taking part  •  " + couples + " couple" + (couples == 1 ? "" : "s")
                + "  •  spouses never draw each other");
    }

    private Member selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(ctx.window(), "Select someone in the list first.");
            return null;
        }
        return ctx.data().getMembers().get(table.convertRowIndexToModel(row));
    }

    /** Sends a clearly-labelled test (with a pretend giftee) to only the selected people. */
    private void sendTest() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(ctx.window(), "Select the people to test first.\n"
                    + "Hold \u2318 (Command) and click to select several.", "Send test message",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<Member> people = new ArrayList<>();
        StringBuilder list = new StringBuilder();
        for (int r : rows) {
            Member m = ctx.data().getMembers().get(table.convertRowIndexToModel(r));
            people.add(m);
            list.append("\n   \u2022 ").append(m.getName()).append("  (").append(NotificationService.describeRoute(m)).append(')');
        }
        int ok = JOptionPane.showConfirmDialog(ctx.window(), "Send a TEST message to only these people?"
                        + list + "\n\nThey'll get the real festive message, but marked as a test, with a pretend giftee ("
                        + NotificationService.TEST_RECIPIENT + ").\nNo real matches are revealed and nobody is marked as told.",
                "Send test message", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) Sender.test(ctx, people);
    }

    private void add() {
        Member m = new Member();
        if (new MemberDialog(ctx.window(), ctx.data(), m, true).showDialog()) {
            if (!ctx.data().getMembers().contains(m)) ctx.data().getMembers().add(m);
            ctx.saveAndRefresh();
        }
    }

    private void edit() {
        Member m = selected();
        if (m != null && new MemberDialog(ctx.window(), ctx.data(), m, false).showDialog()) ctx.saveAndRefresh();
    }

    private void delete() {
        Member m = selected();
        if (m == null) return;
        int r = JOptionPane.showConfirmDialog(ctx.window(),
                "Remove " + m.getName() + " from the family list?\nPast years' history is kept.",
                "Remove member", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            ctx.data().removeMember(m);
            ctx.saveAndRefresh();
        }
    }

    private class Model extends AbstractTableModel {
        private final String[] cols = {"Name", "Spouse / partner", "Send by", "Contact", "Taking part"};
        private List<Member> rows() { return ctx.data().getMembers(); }
        @Override public int getRowCount() { return rows().size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 4 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int r, int c) { return c == 4; }
        @Override public void setValueAt(Object v, int r, int c) {
            rows().get(r).setActive((Boolean) v);
            ctx.saveAndRefresh();
        }
        @Override public Object getValueAt(int r, int c) {
            Member m = rows().get(r);
            return switch (c) {
                case 0 -> m.getName();
                case 1 -> m.getSpouseId() == null ? "" : ctx.data().nameOf(m.getSpouseId());
                case 2 -> m.getChannel().usesMessages()
                        ? m.getChannel() + " \u00B7 " + m.getPlatform().shortLabel() : m.getChannel().toString();
                case 3 -> switch (m.getChannel()) {
                    case EMAIL -> m.getEmail();
                    case IMESSAGE -> m.getPhone();
                    case BOTH -> m.getEmail() + "  /  " + m.getPhone();
                };
                default -> m.isActive();
            };
        }
    }
}
