package com.family.secretsanta.core;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.model.Member;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MatcherTest {

    /** 10 people: 4 couples + 2 singles. */
    private static AppData family() {
        AppData d = new AppData();
        String[] names = {"Ann", "Bob", "Cat", "Dan", "Eve", "Fred", "Gail", "Hank", "Ivy", "Jon"};
        for (String n : names) d.getMembers().add(new Member(n));
        List<Member> m = d.getMembers();
        d.setSpouse(m.get(0), m.get(1));
        d.setSpouse(m.get(2), m.get(3));
        d.setSpouse(m.get(4), m.get(5));
        d.setSpouse(m.get(6), m.get(7));
        return d;
    }

    private static void assertValid(AppData d, Map<String, String> pairs, int year, int lookback) {
        List<Member> ms = d.activeMembers();
        assertEquals(ms.size(), pairs.size());
        assertEquals(new HashSet<>(pairs.keySet()), new HashSet<>(pairs.values()), "everyone gives and receives once");
        for (var e : pairs.entrySet()) {
            Member g = d.find(e.getKey()).orElseThrow();
            Member r = d.find(e.getValue()).orElseThrow();
            assertNotEquals(g, r, "no self");
            assertNotEquals(g.getSpouseId(), r.getId(), "no spouse");
            for (int y = year - lookback; y < year; y++) {
                Draw past = d.draw(y);
                if (past != null) assertNotEquals(r.getId(), past.getPairs().get(g.getId()), "no repeat from " + y);
            }
        }
    }

    @RepeatedTest(25)
    void tenYearsInARowRespectAllRules() throws Exception {
        AppData d = family();
        Random rnd = new Random();
        for (int year = 2020; year < 2030; year++) {
            Map<String, String> pairs = Matcher.draw(d.activeMembers(), d.getDraws().values(), year, 2, rnd);
            assertValid(d, pairs, year, 2);
            d.getDraws().put(year, new Draw(year, pairs, year + "-11-01T09:00"));
        }
    }

    @Test
    void inactiveMembersAreLeftOut() throws Exception {
        AppData d = family();
        d.getMembers().get(9).setActive(false);
        var pairs = Matcher.draw(d.activeMembers(), List.of(), 2026, 2, new Random(1));
        assertEquals(9, pairs.size());
        assertFalse(pairs.containsKey(d.getMembers().get(9).getId()));
        assertFalse(pairs.containsValue(d.getMembers().get(9).getId()));
    }

    @Test
    void twoCouplesCannotGoThreeYearsWithoutRepeats() throws Exception {
        AppData d = new AppData();
        for (String n : List.of("A", "B", "C", "D")) d.getMembers().add(new Member(n));
        var m = d.getMembers();
        d.setSpouse(m.get(0), m.get(1));
        d.setSpouse(m.get(2), m.get(3));
        Random rnd = new Random(7);
        for (int y = 2024; y <= 2025; y++) {
            var p = Matcher.draw(d.activeMembers(), d.getDraws().values(), y, 2, rnd);
            d.getDraws().put(y, new Draw(y, p, ""));
        }
        assertThrows(Matcher.NoValidMatchException.class,
                () -> Matcher.draw(d.activeMembers(), d.getDraws().values(), 2026, 2, rnd));
        // ...but works once only last year is avoided
        var p = Matcher.draw(d.activeMembers(), d.getDraws().values(), 2026, 1, rnd);
        assertValid(d, p, 2026, 1);
        // auto mode relaxes automatically rather than skipping November 1
        assertEquals(4, AutoRunner.drawWithFallback(d, 2026).getPairs().size());
    }

    @Test
    void historyOlderThanWindowIsAllowed() {
        AppData d = family();
        Member a = d.getMembers().get(0), c = d.getMembers().get(2);
        Draw old = new Draw(2023, Map.of(a.getId(), c.getId()), "");
        Draw recent = new Draw(2025, Map.of(a.getId(), c.getId()), "");
        assertTrue(Matcher.isAllowed(a, c, List.of(old), 2026, 2));
        assertFalse(Matcher.isAllowed(a, c, List.of(recent), 2026, 2));
        assertFalse(Matcher.isAllowed(a, d.getMembers().get(1), List.of(), 2026, 2), "spouse");
    }

    @Test
    void tooFewPeople() {
        AppData d = new AppData();
        d.getMembers().add(new Member("Solo"));
        d.getMembers().add(new Member("Duo"));
        assertThrows(Matcher.NoValidMatchException.class,
                () -> Matcher.draw(d.activeMembers(), List.of(), 2026, 2, new Random()));
    }
}
