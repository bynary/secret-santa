package com.family.secretsanta.ui;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Member;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
        add.addActionListener(e -> add());
        edit.addActionListener(e -> edit());
        del.addActionListener(e -> delete());
        add(Theme.row(FlowLayout.LEFT, add, edit, del), BorderLayout.SOUTH);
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
                case 2 -> m.getChannel().toString();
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
