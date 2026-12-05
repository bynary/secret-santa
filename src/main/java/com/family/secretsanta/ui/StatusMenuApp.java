package com.family.secretsanta.ui;

import com.family.secretsanta.core.AutoRunner;
import com.family.secretsanta.core.LaunchAgent;
import com.family.secretsanta.core.Season;
import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.store.AppLocks;
import com.family.secretsanta.store.DataStore;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The app's home: a gift in the macOS menu bar. The window opens only when chosen from this menu.
 * While running, the app also handles the November 1 delivery itself (the launchd job steps aside).
 */
public class StatusMenuApp {
    private final DataStore store;
    private final AppLocks.Held instanceLock;
    private MainFrame frame;
    private TrayIcon tray;

    private final MenuItem countdown = new MenuItem();
    private final MenuItem status = new MenuItem();
    private final CheckboxMenuItem loginItem = new CheckboxMenuItem("Open at Login");
    private final CheckboxMenuItem autoItem = new CheckboxMenuItem("Automatic November 1 Delivery");
    private final AtomicBoolean delivering = new AtomicBoolean();
    private LocalDate lastAutoAttempt;

    public StatusMenuApp(DataStore store, AppLocks.Held instanceLock) {
        this.store = store;
        this.instanceLock = instanceLock;
    }

    public static boolean supported() { return SystemTray.isSupported(); }

    /** Call on the event thread. {@code launchedByUser}: show a hint that the app is in the menu bar. */
    public void start(boolean launchedByUser) throws AWTException {
        PopupMenu menu = new PopupMenu();
        countdown.setEnabled(false);
        status.setEnabled(false);
        menu.add(countdown);
        menu.add(status);
        menu.addSeparator();
        menu.add(item("Open Secret Santa…", () -> openWindow("family")));
        menu.add(item("This Year's Draw…", () -> openWindow("draw")));
        menu.add(item("Settings…", () -> openWindow("settings")));
        menu.addSeparator();
        if (DataStore.isMac()) {
            loginItem.addItemListener(e -> setLoginItem(loginItem.getState()));
            autoItem.addItemListener(e -> setAutoDelivery(autoItem.getState()));
            menu.add(loginItem);
            menu.add(autoItem);
            menu.addSeparator();
        }
        menu.add(item("Quit Secret Santa", this::quit));

        tray = new TrayIcon(Decorations.menuBarIcon(), "Family Secret Santa", menu);
        tray.setImageAutoSize(true);
        SystemTray.getSystemTray().add(tray);

        firstRunLoginItem();
        refreshMenu();
        new Timer(60_000, e -> { refreshMenu(); maybeAutoDeliver(); }).start();
        Timer soon = new Timer(5_000, e -> maybeAutoDeliver());
        soon.setRepeats(false);
        soon.start();

        if (launchedByUser) {
            notify("Secret Santa is in your menu bar", "Click the gift at the top of the screen to open it.",
                    TrayIcon.MessageType.INFO);
        } else {
            nudgeIfPending();
        }
    }

    private static MenuItem item(String label, Runnable action) {
        MenuItem mi = new MenuItem(label);
        mi.addActionListener(e -> action.run());
        return mi;
    }

    // ---- window ----

    void openWindow(String tab) {
        if (frame == null) {
            frame = new MainFrame(store, true);
            frame.setOnChange(this::refreshMenu);
        } else if (!frame.isVisible() && store.changedOnDisk()) {
            reload();
        }
        frame.select(tab);
        frame.setVisible(true);
        frame.setState(Frame.NORMAL);
        frame.toFront();
        frame.requestFocus();
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_REQUEST_FOREGROUND)) {
            Desktop.getDesktop().requestForeground(true);
        }
    }

    private void reload() {
        try {
            store.load();
        } catch (Exception e) {
            notify("Secret Santa", "Couldn't read your data: " + e.getMessage(), TrayIcon.MessageType.ERROR);
        }
        if (frame != null) frame.refreshAll();
        refreshMenu();
    }

    // ---- menu state ----

    void refreshMenu() {
        LocalDate today = LocalDate.now();
        long sleeps = Season.daysUntilChristmas(today);
        countdown.setLabel("🎄 " + (sleeps == 0 ? "Merry Christmas!"
                : sleeps + (sleeps == 1 ? " sleep" : " sleeps") + " until Christmas"));
        status.setLabel(statusLine(store.data(), today));
        loginItem.setState(LaunchAgent.isLoginItemInstalled());
        autoItem.setState(LaunchAgent.isInstalled());
        if (tray != null) tray.setToolTip("Family Secret Santa — " + status.getLabel());
    }

    static String statusLine(AppData data, LocalDate today) {
        int year = today.getYear();
        Draw d = data.draw(year);
        if (d == null) {
            return Season.inDeliveryWindow(today) ? year + ": names not drawn yet"
                    : "Names go out " + Season.nextDelivery(today).format(DateTimeFormatter.ofPattern("MMM d"));
        }
        if (d.allNotified()) return year + ": everyone has been told ✔";
        return year + ": " + d.getNotified().size() + " of " + d.getPairs().size() + " told";
    }

    // ---- toggles ----

    private void setLoginItem(boolean on) {
        try {
            if (on) LaunchAgent.installLoginItem(); else LaunchAgent.uninstallLoginItem();
            store.data().getSettings().setLoginItemConfigured(true);
            store.save();
        } catch (Exception e) {
            notify("Secret Santa", "Couldn't change Open at Login: " + e.getMessage(), TrayIcon.MessageType.ERROR);
        }
        afterToggle();
    }

    private void setAutoDelivery(boolean on) {
        try {
            if (on) LaunchAgent.install(store.data().getSettings().getSendHour()); else LaunchAgent.uninstall();
        } catch (Exception e) {
            notify("Secret Santa", "Couldn't change automatic delivery: " + e.getMessage(), TrayIcon.MessageType.ERROR);
        }
        afterToggle();
    }

    private void afterToggle() {
        refreshMenu();
        if (frame != null) frame.refreshAll();
    }

    /** "Open at Login" starts out on, so the app is always there to deliver; the menu turns it off. */
    private void firstRunLoginItem() {
        if (!DataStore.isMac() || store.data().getSettings().isLoginItemConfigured()) return;
        try {
            LaunchAgent.installLoginItem();
            store.data().getSettings().setLoginItemConfigured(true);
            store.save();
        } catch (Exception ignored) { }
    }

    // ---- November 1 delivery while the app is running ----

    /** Once a day after the chosen hour, from Nov 1 to Christmas, when automatic delivery is on. */
    private void maybeAutoDeliver() {
        if (!DataStore.isMac() || !LaunchAgent.isInstalled()) return;
        LocalDate today = LocalDate.now();
        if (!Season.inDeliveryWindow(today) || today.equals(lastAutoAttempt)) return;
        if (LocalTime.now().getHour() < store.data().getSettings().getSendHour()) return;
        if (store.changedOnDisk() && (frame == null || !frame.isVisible())) reload();
        Draw d = store.data().draw(today.getYear());
        lastAutoAttempt = today;
        if (d != null && d.allNotified()) return;
        if (!delivering.compareAndSet(false, true)) return;
        new SwingWorker<AutoRunner.Outcome, Void>() {
            @Override protected AutoRunner.Outcome doInBackground() throws Exception {
                try (AppLocks.Held lock = AppLocks.tryDelivery(store.dir())) {
                    return lock == null ? null : AutoRunner.deliver(store, LocalDate.now());
                }
            }
            @Override protected void done() {
                delivering.set(false);
                try {
                    AutoRunner.Outcome o = get();
                    if (o == null) { lastAutoAttempt = null; return; }   // someone else was delivering; try later
                    if (o.acted()) {
                        StatusMenuApp.this.notify(o.title(), o.message(),
                                o.code() == 0 ? TrayIcon.MessageType.INFO : TrayIcon.MessageType.WARNING);
                    }
                } catch (Exception e) {
                    StatusMenuApp.this.notify("Secret Santa", "Delivery failed: " + e.getMessage(),
                            TrayIcon.MessageType.ERROR);
                }
                if (frame != null) frame.refreshAll();
                refreshMenu();
            }
        }.execute();
    }

    /** At login during the season, mention it if people are still waiting and nothing will send automatically. */
    private void nudgeIfPending() {
        LocalDate today = LocalDate.now();
        if (!Season.inDeliveryWindow(today) || LaunchAgent.isInstalled()) return;
        if (store.data().activeMembers().size() < 3) return;
        Draw d = store.data().draw(today.getYear());
        if (d != null && d.allNotified()) return;
        notify("It's Secret Santa season!", d == null ? "Names haven't been drawn yet. Open This Year's Draw from the menu bar."
                : "Some people haven't been told who they have yet.", TrayIcon.MessageType.INFO);
    }

    private void notify(String title, String text, TrayIcon.MessageType type) {
        if (tray != null) tray.displayMessage(title, text, type);
    }

    private void quit() {
        if (tray != null) SystemTray.getSystemTray().remove(tray);
        if (instanceLock != null) instanceLock.close();
        System.exit(0);
    }
}
