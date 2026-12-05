package com.family.secretsanta.ui;

import com.family.secretsanta.core.LaunchAgent;
import com.family.secretsanta.core.NotificationService;
import com.family.secretsanta.messaging.EmailMessenger;
import com.family.secretsanta.messaging.IMessageMessenger;
import com.family.secretsanta.model.Member;
import com.family.secretsanta.model.Settings;
import com.family.secretsanta.store.DataStore;
import com.family.secretsanta.store.SecretStore;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/** Email account, message wording, rules, and the November 1 automatic delivery switch. */
public class SettingsPanel extends Card {
    private final AppContext ctx;
    private final JTextField host = new JTextField(16);
    private final JSpinner port = new JSpinner(new SpinnerNumberModel(587, 1, 65535, 1));
    private final JTextField user = new JTextField(18);
    private final JPasswordField pass = new JPasswordField(18);
    private final JTextField fromName = new JTextField(18);
    private final JTextField budget = new JTextField(10);
    private final JTextField exchange = new JTextField(18);
    private final JSpinner history = new JSpinner(new SpinnerNumberModel(2, 0, 10, 1));
    private final JSpinner hour = new JSpinner(new SpinnerNumberModel(9, 0, 23, 1));
    private final JTextField subject = new JTextField(30);
    private final JTextArea template = new JTextArea(12, 40);
    private final JLabel autoStatus = new JLabel();
    private final FestiveButton autoBtn = FestiveButton.green("");

    public SettingsPanel(AppContext ctx) {
        super(new BorderLayout(0, 10));
        this.ctx = ctx;
        add(Theme.heading("Workshop Settings"), BorderLayout.NORTH);

        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        int y = 0;
        y = section(left, c, y, "Automatic delivery on November 1");
        c.gridx = 0; c.gridy = y++; c.gridwidth = 2;
        left.add(autoStatus, c);
        c.gridy = y++;
        left.add(autoBtn, c);
        c.gridwidth = 1;
        y = field(left, c, y, "Send at hour (0\u201323)", hour);
        y = section(left, c, y, "Rules");
        y = field(left, c, y, "Spending limit", budget);
        y = field(left, c, y, "Exchange date", exchange);
        y = field(left, c, y, "Avoid repeat matches (years)", history);
        y = section(left, c, y, "Email account (sends the assignments)");
        y = field(left, c, y, "SMTP server", host);
        y = field(left, c, y, "Port", port);
        y = field(left, c, y, "Your email", user);
        y = field(left, c, y, "Password", pass);
        y = field(left, c, y, "From name", fromName);
        JLabel tip = Theme.note("<html><div style='width:330px'>Gmail: turn on 2-Step Verification, create an "
                + "<b>App Password</b>, and paste it above. It's stored in your macOS Keychain.</div></html>");
        c.gridx = 0; c.gridy = y++; c.gridwidth = 2; left.add(tip, c);
        c.gridwidth = 1;
        c.gridy = y; c.weighty = 1;
        left.add(Box.createVerticalGlue(), c);
        JScrollPane leftScroll = new JScrollPane(left);
        leftScroll.setOpaque(false);
        leftScroll.getViewport().setOpaque(false);
        leftScroll.setBorder(BorderFactory.createEmptyBorder());
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);
        leftScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        leftScroll.setPreferredSize(new Dimension(left.getPreferredSize().width + 24, 100));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        JPanel subj = new JPanel(new BorderLayout(6, 0));
        subj.setOpaque(false);
        subj.add(bold("Subject"), BorderLayout.WEST);
        subj.add(subject);
        JPanel msgTop = new JPanel(new BorderLayout(0, 6));
        msgTop.setOpaque(false);
        msgTop.add(sectionLabel("The message each Secret Santa receives"), BorderLayout.NORTH);
        msgTop.add(subj, BorderLayout.CENTER);
        right.add(msgTop, BorderLayout.NORTH);
        template.setLineWrap(true);
        template.setWrapStyleWord(true);
        template.setFont(new Font(Font.SERIF, Font.PLAIN, 14));
        right.add(Theme.scroll(template), BorderLayout.CENTER);
        right.add(Theme.note("<html>Placeholders: {giver} {recipient} {year} {budget} {exchangeDate} {wishlist}</html>"),
                BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(24, 0));
        center.setOpaque(false);
        center.add(leftScroll, BorderLayout.WEST);
        center.add(right, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        FestiveButton save = FestiveButton.green("Save settings");
        FestiveButton gmail = FestiveButton.gold("Use Gmail");
        FestiveButton testMail = FestiveButton.gold("Send test email to me");
        FestiveButton testIm = FestiveButton.gold("Test iMessage…");
        FestiveButton reset = FestiveButton.red("Reset message");
        save.addActionListener(e -> save(true));
        gmail.addActionListener(e -> { host.setText("smtp.gmail.com"); port.setValue(587); });
        testMail.addActionListener(e -> testEmail());
        testIm.addActionListener(e -> testIMessage());
        reset.addActionListener(e -> template.setText(Settings.DEFAULT_TEMPLATE));
        autoBtn.addActionListener(e -> toggleAuto());
        add(Theme.row(FlowLayout.LEFT, save, gmail, testMail, testIm, reset), BorderLayout.SOUTH);
    }

    public void refresh() {
        Settings s = ctx.data().getSettings();
        host.setText(s.getSmtpHost());
        port.setValue(s.getSmtpPort());
        user.setText(s.getSmtpUser());
        pass.setText(new SecretStore(ctx.store().dir()).getPassword(s.getSmtpUser()));
        fromName.setText(s.getFromName());
        budget.setText(s.getBudget());
        exchange.setText(s.getExchangeDate());
        history.setValue(s.getHistoryYears());
        hour.setValue(s.getSendHour());
        subject.setText(s.getSubject());
        template.setText(s.getMessageTemplate());
        template.setCaretPosition(0);
        refreshAuto();
    }

    private void refreshAuto() {
        boolean mac = DataStore.isMac();
        boolean on = mac && LaunchAgent.isInstalled();
        autoStatus.setFont(Theme.ui(Font.BOLD, 13f));
        autoStatus.setForeground(on ? Theme.HOLLY : Theme.CRANBERRY);
        autoStatus.setText(!mac ? "Automatic delivery is available on macOS only."
                : on ? "✔ ON — names are drawn & sent automatically every November 1."
                     : "✘ OFF — turn on so nobody has to remember on November 1.");
        autoBtn.setText(on ? "Turn off automatic delivery" : "Turn on automatic delivery");
        autoBtn.setVisible(mac);
    }

    private boolean save(boolean announce) {
        Settings s = ctx.data().getSettings();
        s.setSmtpHost(host.getText());
        s.setSmtpPort((Integer) port.getValue());
        s.setSmtpUser(user.getText());
        s.setFromName(fromName.getText());
        s.setBudget(budget.getText());
        s.setExchangeDate(exchange.getText());
        s.setHistoryYears((Integer) history.getValue());
        int oldHour = s.getSendHour();
        s.setSendHour((Integer) hour.getValue());
        s.setSubject(subject.getText());
        s.setMessageTemplate(template.getText());
        try {
            String pw = new String(pass.getPassword());
            if (!pw.isEmpty()) new SecretStore(ctx.store().dir()).setPassword(s.getSmtpUser(), pw);
            if (oldHour != s.getSendHour() && DataStore.isMac() && LaunchAgent.isInstalled()) {
                LaunchAgent.install(s.getSendHour());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(ctx.window(), "Couldn't save: " + ex.getMessage());
            return false;
        }
        ctx.saveAndRefresh();
        if (announce) JOptionPane.showMessageDialog(ctx.window(), "Settings saved.");
        return true;
    }

    private void toggleAuto() {
        if (!save(false)) return;
        try {
            if (LaunchAgent.isInstalled()) LaunchAgent.uninstall();
            else {
                LaunchAgent.install(ctx.data().getSettings().getSendHour());
                JOptionPane.showMessageDialog(ctx.window(), "Automatic delivery is ON.\n\n"
                        + "Every November 1 at " + ctx.data().getSettings().getSendHour() + ":00 your Mac will draw names "
                        + "(if you haven't already) and message each Secret Santa.\nIf the Mac is off or asleep, it "
                        + "catches up the next time you log in, and retries anyone missed daily until Christmas.\n\n"
                        + "Tip: send yourself a test first so macOS asks for any permissions now.");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(ctx.window(), "Couldn't change automatic delivery: " + ex.getMessage());
        }
        refreshAuto();
    }

    private void testEmail() {
        if (!save(false)) return;
        Settings s = ctx.data().getSettings();
        Member me = new Member("Organizer");
        me.setEmail(s.getSmtpUser());
        Member sample = new Member("Cousin Example");
        sample.setWishList("Fuzzy socks, a good mystery novel");
        runTest(() -> new EmailMessenger(s, new String(pass.getPassword())).send(me,
                "[TEST] " + NotificationService.render(s.getSubject(), me, sample, s, LocalDate.now().getYear()),
                NotificationService.render(s.getMessageTemplate(), me, sample, s, LocalDate.now().getYear())),
                "Test email sent to " + s.getSmtpUser() + ". Check your inbox!");
    }

    private void testIMessage() {
        String to = JOptionPane.showInputDialog(ctx.window(), "Send a test iMessage to (phone number or Apple ID):");
        if (to == null || to.isBlank()) return;
        Member m = new Member("Test");
        m.setPhone(to.trim());
        runTest(() -> new IMessageMessenger().send(m, "Secret Santa test",
                "Ho ho ho! iMessage delivery from the Secret Santa app works."), "Test iMessage sent to " + to + ".");
    }

    private interface Task { void run() throws Exception; }

    private void runTest(Task t, String okMsg) {
        new SwingWorker<Exception, Void>() {
            @Override protected Exception doInBackground() {
                try { t.run(); return null; } catch (Exception e) { return e; }
            }
            @Override protected void done() {
                try {
                    Exception e = get();
                    if (e == null) JOptionPane.showMessageDialog(ctx.window(), okMsg);
                    else JOptionPane.showMessageDialog(ctx.window(), "That didn't work:\n" + e.getMessage(),
                            "Test failed", JOptionPane.ERROR_MESSAGE);
                } catch (Exception ignored) { }
            }
        }.execute();
    }

    private static JLabel bold(String s) {
        JLabel l = new JLabel(s);
        l.setFont(Theme.ui(Font.BOLD, 13f));
        l.setForeground(Theme.INK);
        return l;
    }

    private static JLabel sectionLabel(String s) {
        JLabel l = new JLabel(s);
        l.setFont(Theme.ui(Font.BOLD, 15f));
        l.setForeground(Theme.HOLLY);
        return l;
    }

    private static int section(JPanel p, GridBagConstraints c, int y, String title) {
        c.gridx = 0; c.gridy = y; c.gridwidth = 2;
        c.insets = new Insets(y == 0 ? 0 : 12, 4, 4, 4);
        p.add(sectionLabel(title), c);
        c.gridwidth = 1;
        c.insets = new Insets(4, 4, 4, 4);
        return y + 1;
    }

    private static int field(JPanel p, GridBagConstraints c, int y, String label, JComponent comp) {
        c.gridx = 0; c.gridy = y; c.fill = GridBagConstraints.NONE;
        p.add(bold(label), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        p.add(comp, c);
        c.fill = GridBagConstraints.NONE; c.weightx = 0;
        return y + 1;
    }
}
