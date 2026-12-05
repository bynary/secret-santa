package com.family.secretsanta.core;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.model.Member;
import com.family.secretsanta.store.DataStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class NotificationServiceTest {

    @Test
    void sendsEachGiverTheirOwnRecipientAndRecordsIt() throws Exception {
        AppData d = new AppData();
        for (String n : List.of("Ann", "Bob", "Cat")) {
            Member m = new Member(n);
            m.setEmail(n.toLowerCase() + "@example.com");
            d.getMembers().add(m);
        }
        d.getMembers().get(1).setWishList("Socks");
        var pairs = Matcher.draw(d.activeMembers(), List.of(), 2026, 2, new Random(3));
        Draw draw = new Draw(2026, pairs, "");
        Map<String, String> inbox = new HashMap<>();
        Map<String, String> sms = new HashMap<>();
        var svc = new NotificationService((to, s, b) -> inbox.put(to.getName(), b), (to, s, b) -> sms.put(to.getName(), b));
        var results = svc.send(d, draw, id -> true);
        assertTrue(results.stream().allMatch(NotificationService.Result::ok));
        assertTrue(draw.allNotified());
        assertTrue(sms.isEmpty());
        for (var e : pairs.entrySet()) {
            String giver = d.nameOf(e.getKey()), recipient = d.nameOf(e.getValue());
            assertTrue(inbox.get(giver).contains(recipient), giver + " should be told " + recipient);
            assertTrue(inbox.get(giver).contains("Ho ho ho, " + giver));
        }
        String bobsSanta = d.nameOf(pairs.entrySet().stream()
                .filter(e -> d.nameOf(e.getValue()).equals("Bob")).findFirst().orElseThrow().getKey());
        assertTrue(inbox.get(bobsSanta).contains("Socks"), "wish list included");
    }

    @Test
    void autoRunnerOnlyActsInSeasonAndDrawsOnce(@TempDir Path dir) throws Exception {
        DataStore store = new DataStore(dir);
        store.load();
        for (String n : List.of("Ann", "Bob", "Cat", "Dan")) store.data().getMembers().add(new Member(n));
        store.save();

        assertEquals(0, AutoRunner.run(store, LocalDate.of(2026, 10, 31)));
        assertNull(new DataStore(dir).load().draw(2026), "nothing happens before Nov 1");

        // On Nov 1 it draws; sending fails (no email configured) so it reports failure and will retry.
        assertEquals(2, AutoRunner.run(store, LocalDate.of(2026, 11, 1)));
        var first = new DataStore(dir).load().draw(2026).getPairs();
        assertEquals(4, first.size());
        AutoRunner.run(store, LocalDate.of(2026, 11, 2));
        assertEquals(first, new DataStore(dir).load().draw(2026).getPairs(), "retry keeps the same draw");
    }
}
