package com.family.secretsanta.core;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.store.DataStore;
import com.family.secretsanta.store.SecretStore;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Headless mode run by launchd: draw (if needed) and message anyone not yet notified. */
public final class AutoRunner {
    private AutoRunner() { }

    public static int run(DataStore store, LocalDate today) {
        try {
            AppData data = store.load();
            int year = today.getYear();
            if (!Season.inDeliveryWindow(today)) {
                log("Not delivery season (" + today + "); nothing to do.");
                return 0;
            }
            Draw draw = data.draw(year);
            if (draw == null) {
                draw = drawWithFallback(data, year);
                data.getDraws().put(year, draw);
                store.save();
                log("Drew names for " + year + " (" + draw.getPairs().size() + " people).");
            }
            if (draw.allNotified()) {
                log("Everyone has already been notified for " + year + ".");
                return 0;
            }
            Draw d = draw;
            NotificationService svc = NotificationService.create(data.getSettings(),
                    new SecretStore(store.dir()).getPassword(data.getSettings().getSmtpUser()));
            List<NotificationService.Result> results = svc.send(data, draw, id -> !d.isNotified(id));
            store.save();
            long ok = results.stream().filter(NotificationService.Result::ok).count();
            results.forEach(r -> log((r.ok() ? "  OK   " : "  FAIL ") + r.giverName() + ": " + r.detail()));
            notifyMac("Secret Santa", ok + " of " + results.size() + " assignments sent"
                    + (ok < results.size() ? ". Will retry tomorrow." : ". Ho ho ho!"));
            return ok == results.size() ? 0 : 2;
        } catch (Matcher.NoValidMatchException e) {
            log("Could not draw names: " + e.getMessage());
            notifyMac("Secret Santa needs you", "Couldn't draw names automatically. Open the app to fix it.");
            return 3;
        } catch (Exception e) {
            log("Error: " + e);
            return 1;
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

    private static void log(String msg) {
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
