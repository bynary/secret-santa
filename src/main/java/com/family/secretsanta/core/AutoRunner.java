package com.family.secretsanta.core;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.store.AppLocks;
import com.family.secretsanta.store.DataStore;
import com.family.secretsanta.store.SecretStore;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * The November 1 job: draw names (if needed) and message anyone not yet told. Run headlessly by launchd
 * ({@link #run}) or from inside the menu bar app ({@link #deliver}).
 */
public final class AutoRunner {
    private AutoRunner() { }

    /** What a delivery attempt did, for logs and notifications. */
    public record Outcome(int code, boolean acted, String title, String message) { }

    /** Headless entry point used by launchd ({@code --auto}). */
    public static int run(DataStore store, LocalDate today) {
        try (AppLocks.Held ignored = AppLocks.delivery(store.dir())) {
            if (AppLocks.isAppRunning(store.dir())) {
                log("The Secret Santa menu bar app is running; it handles delivery.");
                return 0;
            }
            store.load();
            Outcome o = deliver(store, today);
            log(o.title() + ": " + o.message());
            if (o.acted()) notifyMac(o.title(), o.message());
            return o.code();
        } catch (Exception e) {
            log("Error: " + e);
            return 1;
        }
    }

    /**
     * Draws (if needed) and sends to everyone not yet told, using the data already in {@code store}. The caller
     * must hold the delivery lock. Does nothing outside November 1 to Christmas.
     */
    public static Outcome deliver(DataStore store, LocalDate today) {
        try {
            AppData data = store.data();
            int year = today.getYear();
            if (!Season.inDeliveryWindow(today)) {
                return new Outcome(0, false, "Nothing to do", "It isn't delivery season (" + today + ").");
            }
            Draw draw = data.draw(year);
            if (draw == null) {
                draw = drawWithFallback(data, year);
                data.getDraws().put(year, draw);
                store.save();
                log("Drew names for " + year + " (" + draw.getPairs().size() + " people).");
            }
            if (draw.allNotified()) {
                return new Outcome(0, false, "Nothing to do", "Everyone has already been told for " + year + ".");
            }
            Draw d = draw;
            NotificationService svc = NotificationService.create(data.getSettings(),
                    new SecretStore(store.dir()).getPassword(data.getSettings().getSmtpUser()));
            List<NotificationService.Result> results = svc.send(data, draw, id -> !d.isNotified(id));
            store.save();
            long ok = results.stream().filter(NotificationService.Result::ok).count();
            results.forEach(r -> log((r.ok() ? "  OK   " : "  FAIL ") + r.giverName() + ": " + r.detail()));
            return new Outcome(ok == results.size() ? 0 : 2, true, "Secret Santa",
                    ok + " of " + results.size() + " assignments sent"
                            + (ok < results.size() ? ". Will retry tomorrow." : ". Ho ho ho!"));
        } catch (Matcher.NoValidMatchException e) {
            log("Could not draw names: " + e.getMessage());
            return new Outcome(3, true, "Secret Santa needs you",
                    "Couldn't draw names automatically. Open the app to fix it.");
        } catch (Exception e) {
            log("Error: " + e);
            return new Outcome(1, true, "Secret Santa problem", "Delivery failed: " + e.getMessage());
        }
    }

    /** Try the configured repeat window; if impossible, shrink it rather than miss November 1 entirely. */
    static Draw drawWithFallback(AppData data, int year) throws Matcher.NoValidMatchException {
        int lookback = data.getSettings().getHistoryYears();
        Matcher.NoValidMatchException last = null;
        for (int lb = lookback; lb >= 0; lb--) {
            try {
                Map<String, String> pairs = Matcher.draw(data.activeMembers(), data.getDraws().values(),
                        year, lb, new SecureRandom());
                if (lb < lookback) log("WARNING: had to relax repeat-avoidance from " + lookback + " to " + lb + " year(s).");
                return new Draw(year, pairs, LocalDateTime.now().toString());
            } catch (Matcher.NoValidMatchException e) {
                last = e;
            }
        }
        throw last;
    }

    static void log(String msg) {
        System.out.println(LocalDateTime.now().withNano(0) + "  " + msg);
    }

    private static void notifyMac(String title, String text) {
        if (!DataStore.isMac()) return;
        try {
            new ProcessBuilder("osascript", "-e",
                    "on run argv\n display notification (item 2 of argv) with title (item 1 of argv)\nend run",
                    title, text).start().waitFor();
        } catch (Exception ignored) { }
    }
}
