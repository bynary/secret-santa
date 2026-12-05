package com.family.secretsanta.ui;

import com.family.secretsanta.core.NotificationService;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.model.Member;
import com.family.secretsanta.store.SecretStore;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Runs message sending off the UI thread with a small "elves at work" dialog, then shows a report. */
final class Sender {
    private Sender() { }

    /** Sends real assignments. */
    static void send(AppContext ctx, Draw draw, Predicate<String> which) {
        run(ctx, "The elves are delivering the assignments\u2026", false,
                svc -> svc.send(ctx.data(), draw, which));
    }

    /** Sends a test message (pretend recipient) to just these people. */
    static void test(AppContext ctx, List<Member> people) {
        run(ctx, "Sending a test sleigh ride to " + people.size() + (people.size() == 1 ? " person" : " people") + "\u2026",
                true, svc -> svc.sendTest(ctx.data().getSettings(), people));
    }

    private static void run(AppContext ctx, String busyText, boolean test,
                            Function<NotificationService, List<NotificationService.Result>> job) {
        JDialog busy = new JDialog(ctx.window(), "Sending", Dialog.ModalityType.APPLICATION_MODAL);
        JLabel msg = new JLabel("The elves are delivering the assignments…", SwingConstants.CENTER);
        msg.setFont(Theme.ui(Font.BOLD, 14f));
        msg.setBorder(BorderFactory.createEmptyBorder(22, 30, 10, 30));
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Theme.CREAM);
        p.add(msg, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(0, 30, 22, 30));
        b.add(bar);
        p.add(b, BorderLayout.SOUTH);
        busy.setContentPane(p);
        busy.pack();
        busy.setLocationRelativeTo(ctx.window());

        new SwingWorker<List<NotificationService.Result>, Void>() {
            @Override protected List<NotificationService.Result> doInBackground() {
                String pw = new SecretStore(ctx.store().dir()).getPassword(ctx.data().getSettings().getSmtpUser());
                return job.apply(NotificationService.create(ctx.data().getSettings(), pw));
            }
            @Override protected void done() {
                busy.dispose();
                try {
                    List<NotificationService.Result> rs = get();
                    if (!test) ctx.saveAndRefresh();
                    StringBuilder sb = new StringBuilder();
                    long ok = rs.stream().filter(NotificationService.Result::ok).count();
                    sb.append(ok).append(" of ").append(rs.size()).append(" sent.\n\n");
                    for (var r : rs) sb.append(r.ok() ? "✔ " : "✘ ").append(r.giverName())
                            .append(": ").append(r.detail()).append('\n');
                    JTextArea area = new JTextArea(sb.toString(), Math.min(16, rs.size() + 3), 60);
                    area.setEditable(false);
                    area.setLineWrap(true);
                    JOptionPane.showMessageDialog(ctx.window(), new JScrollPane(area),
                            ok == rs.size() ? (test ? "Test messages delivered" : "Ho ho ho! All delivered")
                                    : "Some messages didn't go out",
                            ok == rs.size() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(ctx.window(), "Sending failed: " + e.getMessage());
                }
            }
        }.execute();
        busy.setVisible(true);
    }
}
