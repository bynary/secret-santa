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
        Map<String, com.family.secretsanta.messaging.Assignment> inbox = new HashMap<>();
        Map<String, com.family.secretsanta.messaging.Assignment> texts = new HashMap<>();
        var svc = new NotificationService((to, a) -> inbox.put(to.getName(), a), (to, a) -> texts.put(to.getName(), a));
        var results = svc.send(d, draw, id -> true);
        assertTrue(results.stream().allMatch(NotificationService.Result::ok));
        assertTrue(draw.allNotified());
        assertTrue(texts.isEmpty());
        for (var e : pairs.entrySet()) {
            String giver = d.nameOf(e.getKey()), recipient = d.nameOf(e.getValue());
            assertEquals(recipient, inbox.get(giver).recipient(), giver + " should be told " + recipient);
            assertFalse(inbox.get(giver).test());
        }
        String bobsSanta = d.nameOf(pairs.entrySet().stream()
                .filter(e -> d.nameOf(e.getValue()).equals("Bob")).findFirst().orElseThrow().getKey());
        assertEquals("Socks", inbox.get(bobsSanta).wishList(), "wish list included");
    }

    @Test
    void testMessagesGoOnlyToSelectedPeopleAndRevealNothing() throws Exception {
        AppData d = new AppData();
        for (String n : List.of("Ann", "Bob", "Cat", "Dan")) d.getMembers().add(new Member(n));
        d.getMembers().get(1).setChannel(Member.Channel.BOTH);
        d.getMembers().get(1).setPlatform(Member.Platform.ANDROID);
        Draw draw = new Draw(2026, Matcher.draw(d.activeMembers(), List.of(), 2026, 2, new Random(1)), "");
        d.getDraws().put(2026, draw);

        List<String> emailed = new ArrayList<>(), texted = new ArrayList<>();
        List<com.family.secretsanta.messaging.Assignment> sent = new ArrayList<>();
        var svc = new NotificationService((to, a) -> { emailed.add(to.getName()); sent.add(a); },
                (to, a) -> { texted.add(to.getName() + "/" + to.getPlatform().name()); sent.add(a); });
        var results = svc.sendTest(d.getSettings(), List.of(d.getMembers().get(0), d.getMembers().get(1)));

        assertEquals(2, results.size());
        assertEquals(List.of("Ann", "Bob"), emailed);
        assertEquals(List.of("Bob/ANDROID"), texted);
        assertTrue(sent.stream().allMatch(a -> a.test() && a.recipient().equals(NotificationService.TEST_RECIPIENT)));
        assertTrue(draw.getNotified().isEmpty(), "a test never marks anyone as told");
        assertEquals("email + Android text", NotificationService.describeRoute(d.getMembers().get(1)));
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
