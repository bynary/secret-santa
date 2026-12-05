package com.family.secretsanta.ui;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Member;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Objects;

/** Add / edit a family member. */
public class MemberDialog extends JDialog {
    private final JTextField name = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JTextField phone = new JTextField(24);
    private final JComboBox<Member.Channel> channel = new JComboBox<>(Member.Channel.values());
    private final JComboBox<Member.Platform> platform = new JComboBox<>(Member.Platform.values());
    private final JComboBox<Object> spouse = new JComboBox<>();
    private final JTextArea wish = new JTextArea(4, 24);
    private final JCheckBox active = new JCheckBox("Taking part this year");
    private boolean saved;

    private static final String NO_SPOUSE = "— none —";

    public MemberDialog(Window owner, AppData data, Member m, boolean isNew) {
        super(owner, isNew ? "Add family member" : "Edit " + m.getName(), ModalityType.APPLICATION_MODAL);
        Card card = new Card(new BorderLayout(0, 14));
        card.add(Theme.heading(isNew ? "New elf on the list" : "Edit " + m.getName()), BorderLayout.NORTH);

        spouse.addItem(NO_SPOUSE);
        data.getMembers().stream().filter(o -> o != m).forEach(spouse::addItem);
        name.setText(m.getName());
        email.setText(m.getEmail());
        phone.setText(m.getPhone());
        channel.setSelectedItem(m.getChannel());
        platform.setSelectedItem(m.getPlatform());
        platform.setToolTipText("Texts are formatted for this kind of phone");
        channel.addActionListener(e -> platform.setEnabled(((Member.Channel) channel.getSelectedItem()).usesMessages()));
        platform.setEnabled(m.getChannel().usesMessages());
        spouse.setSelectedItem(data.find(m.getSpouseId()).map(o -> (Object) o).orElse(NO_SPOUSE));
        wish.setText(m.getWishList());
        wish.setLineWrap(true);
        wish.setWrapStyleWord(true);
        active.setSelected(m.isActive());
        active.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.WEST;
        int y = 0;
        y = field(form, c, y, "Name", name);
        y = field(form, c, y, "Email", email);
        y = field(form, c, y, "Send assignment by", channel);
        y = field(form, c, y, "Mobile number", phone);
        y = field(form, c, y, "Phone platform", platform);
        y = field(form, c, y, "Spouse / partner", spouse);
        y = field(form, c, y, "Wish list / gift ideas", Theme.scroll(wish));
        c.gridx = 1; c.gridy = y;
        form.add(active, c);
        card.add(form, BorderLayout.CENTER);

        FestiveButton ok = FestiveButton.green(isNew ? "Add to the list" : "Save");
        FestiveButton cancel = FestiveButton.red("Cancel");
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            String err = validateInput(data, m);
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Check the details", JOptionPane.WARNING_MESSAGE);
                return;
            }
            m.setName(name.getText());
            m.setEmail(email.getText());
            m.setPhone(phone.getText());
            m.setChannel((Member.Channel) channel.getSelectedItem());
            m.setPlatform((Member.Platform) platform.getSelectedItem());
            m.setWishList(wish.getText());
            m.setActive(active.isSelected());
            Object sp = spouse.getSelectedItem();
            Member newSpouse = sp instanceof Member mm ? mm : null;
            if (!Objects.equals(m.getSpouseId(), newSpouse == null ? null : newSpouse.getId())) {
                if (newSpouse != null && newSpouse.getSpouseId() != null && !newSpouse.getSpouseId().equals(m.getId())) {
                    int r = JOptionPane.showConfirmDialog(this, newSpouse.getName() + " is currently linked to "
                            + data.nameOf(newSpouse.getSpouseId()) + ". Replace that link?", "Spouse",
                            JOptionPane.YES_NO_OPTION);
                    if (r != JOptionPane.YES_OPTION) return;
                }
                if (isNew && !data.getMembers().contains(m)) data.getMembers().add(m);
                data.setSpouse(m, newSpouse);
            }
            saved = true;
            dispose();
        });
        card.add(Theme.row(FlowLayout.RIGHT, cancel, ok), BorderLayout.SOUTH);
        getRootPane().setDefaultButton(ok);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.PINE);
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        root.add(card);
        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    private String validateInput(AppData data, Member m) {
        String n = name.getText().trim();
        if (n.isEmpty()) return "Please enter a name.";
        boolean dup = data.getMembers().stream().anyMatch(o -> o != m && o.getName().equalsIgnoreCase(n));
        if (dup) return "There's already someone called " + n + ". Add a last initial to tell them apart.";
        Member.Channel ch = (Member.Channel) channel.getSelectedItem();
        String em = email.getText().trim();
        if (ch.usesEmail() && !em.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
            return "Please enter a valid email address (or choose Text message).";
        if (ch.usesMessages() && phone.getText().trim().isEmpty())
            return "Please enter a mobile number for text messages (an Apple ID email also works for iPhones).";
        return null;
    }

    private static int field(JPanel p, GridBagConstraints c, int y, String label, JComponent comp) {
        c.gridx = 0; c.gridy = y; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(Theme.ui(Font.BOLD, 13f));
        l.setForeground(Theme.INK);
        p.add(l, c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        p.add(comp, c);
        return y + 1;
    }

    /** @return true if the user saved. */
    public boolean showDialog() {
        setVisible(true);
        return saved;
    }
}
