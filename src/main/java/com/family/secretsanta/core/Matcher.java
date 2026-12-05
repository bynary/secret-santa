package com.family.secretsanta.core;

import com.family.secretsanta.model.Draw;
import com.family.secretsanta.model.Member;

import java.util.*;

/**
 * Draws names. Rules:
 * <ul>
 *   <li>nobody draws themselves;</li>
 *   <li>spouses never draw each other;</li>
 *   <li>nobody gets someone they had in any of the previous {@code lookbackYears} years.</li>
 * </ul>
 * Uses randomized backtracking that always expands the most-constrained giver first, so it either finds a
 * valid assignment or proves that none exists.
 */
public final class Matcher {

    public static class NoValidMatchException extends Exception {
        public NoValidMatchException(String msg) { super(msg); }
    }

    private Matcher() { }

    public static Map<String, String> draw(List<Member> participants, Collection<Draw> history,
                                           int year, int lookbackYears, Random rnd) throws NoValidMatchException {
        if (participants.size() < 3) {
            throw new NoValidMatchException("You need at least 3 participating family members to draw names.");
        }
        List<String> ids = new ArrayList<>(participants.stream().map(Member::getId).toList());
        Map<String, Member> byId = new HashMap<>();
        participants.forEach(m -> byId.put(m.getId(), m));

        Map<String, List<String>> options = new HashMap<>();
        for (Member giver : participants) {
            List<String> allowed = new ArrayList<>();
            for (Member r : participants) {
                if (isAllowed(giver, r, history, year, lookbackYears)) allowed.add(r.getId());
            }
            if (allowed.isEmpty()) {
                throw new NoValidMatchException(giver.getName() + " has nobody left they're allowed to draw "
                        + "(spouse and the last " + lookbackYears + " year(s) of matches are excluded).");
            }
            options.put(giver.getId(), allowed);
        }

        Collections.shuffle(ids, rnd);
        Map<String, String> result = new LinkedHashMap<>();
        if (!solve(ids, options, new HashSet<>(), result, rnd)) {
            throw new NoValidMatchException("There's no way to draw names this year that keeps spouses apart and "
                    + "avoids repeating the last " + lookbackYears + " year(s) of matches. "
                    + "Try a shorter repeat-avoidance window, or add more participants.");
        }
        // Present in a stable, readable order (by giver name).
        Map<String, String> ordered = new LinkedHashMap<>();
        participants.stream().sorted(Comparator.comparing(Member::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(m -> ordered.put(m.getId(), result.get(m.getId())));
        return ordered;
    }

    public static boolean isAllowed(Member giver, Member recipient, Collection<Draw> history,
                                    int year, int lookbackYears) {
        if (giver.getId().equals(recipient.getId())) return false;
        if (recipient.getId().equals(giver.getSpouseId()) || giver.getId().equals(recipient.getSpouseId())) return false;
        for (Draw d : history) {
            if (d.getYear() < year && d.getYear() >= year - lookbackYears
                    && recipient.getId().equals(d.getPairs().get(giver.getId()))) {
                return false;
            }
        }
        return true;
    }

    private static boolean solve(List<String> givers, Map<String, List<String>> options,
                                 Set<String> taken, Map<String, String> result, Random rnd) {
        if (result.size() == givers.size()) return true;
        // Most-constrained unassigned giver first.
        String best = null;
        List<String> bestFree = null;
        for (String g : givers) {
            if (result.containsKey(g)) continue;
            List<String> free = new ArrayList<>();
            for (String r : options.get(g)) if (!taken.contains(r)) free.add(r);
            if (free.isEmpty()) return false;
            if (bestFree == null || free.size() < bestFree.size()) { best = g; bestFree = free; }
        }
        Collections.shuffle(bestFree, rnd);
        for (String r : bestFree) {
            result.put(best, r);
            taken.add(r);
            if (solve(givers, options, taken, result, rnd)) return true;
            result.remove(best);
            taken.remove(r);
        }
        return false;
    }
}
