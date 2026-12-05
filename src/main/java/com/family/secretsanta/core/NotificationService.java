package com.family.secretsanta.core;

import com.family.secretsanta.messaging.Assignment;
import com.family.secretsanta.messaging.EmailMessenger;
import com.family.secretsanta.messaging.Messenger;
import com.family.secretsanta.messaging.TextMessenger;
import com.family.secretsanta.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;

/** Sends each giver their assignment (or a test message), formatted for how they're reached. */
public class NotificationService {

    public record Result(String giverName, boolean ok, String detail) { }

    /** The pretend match used in test messages, so a test never reveals a real assignment. */
    public static final String TEST_RECIPIENT = "Rudolph the Red-Nosed Reindeer";
    public static final String TEST_WISHLIST = "Fresh carrots\nNose polish (extra shiny)\nA cozy stable blanket";

    private final Messenger email;
    private final Messenger text;

    public NotificationService(Messenger email, Messenger text) {
        this.email = email;
        this.text = text;
    }

    public static NotificationService create(Settings s, String smtpPassword) {
        return new NotificationService(new EmailMessenger(s, smtpPassword), new TextMessenger());
    }

    public static Assignment assignment(Settings s, String giver, String recipient, String wishList,
                                        int year, boolean test) {
        return new Assignment(giver, recipient, year, wishList, s.getBudget(), s.getExchangeDate(),
                s.getPersonalNote(), s.getFromName(), s.getSubject(), test);
    }

    /** Sends the real assignment to every giver in {@code draw} matching {@code which}; marks successes as told. */
    public List<Result> send(AppData data, Draw draw, Predicate<String> which) {
        List<Result> results = new ArrayList<>();
        for (Map.Entry<String, String> e : draw.getPairs().entrySet()) {
            if (!which.test(e.getKey())) continue;
            Optional<Member> giver = data.find(e.getKey());
            Optional<Member> recipient = data.find(e.getValue());
            if (giver.isEmpty() || recipient.isEmpty()) {
                results.add(new Result(data.nameOf(e.getKey()), false, "member no longer exists"));
                continue;
            }
            Assignment a = assignment(data.getSettings(), giver.get().getName(), recipient.get().getName(),
                    recipient.get().getWishList(), draw.getYear(), false);
            Delivery d = deliver(giver.get(), a);
            if (!d.sent.isEmpty()) {
                draw.getNotified().put(e.getKey(), LocalDateTime.now().withNano(0)
                        .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + " via " + String.join(" + ", d.sent));
            }
            results.add(d.result(giver.get().getName()));
        }
        return results;
    }

    /** Sends a clearly-labelled test message (with a pretend recipient) to just these people. Records nothing. */
    public List<Result> sendTest(Settings s, List<Member> people) {
        int year = LocalDate.now().getYear();
        List<Result> results = new ArrayList<>();
        for (Member m : people) {
            Assignment a = assignment(s, m.getName(), TEST_RECIPIENT, TEST_WISHLIST, year, true);
            results.add(deliver(m, a).result(m.getName()));
        }
        return results;
    }

    /** How a member will be reached, e.g. "email + iPhone text". */
    public static String describeRoute(Member m) {
        List<String> parts = new ArrayList<>();
        if (m.getChannel().usesEmail()) parts.add("email");
        if (m.getChannel().usesMessages()) parts.add(m.getPlatform().shortLabel() + " text");
        return String.join(" + ", parts);
    }

    private record Delivery(List<String> sent, List<String> errors) {
        Result result(String name) {
            String detail = sent.isEmpty() ? String.join("; ", errors)
                    : "sent by " + String.join(" + ", sent) + (errors.isEmpty() ? "" : " (" + String.join("; ", errors) + ")");
            return new Result(name, !sent.isEmpty(), detail);
        }
    }

    private Delivery deliver(Member to, Assignment a) {
        List<String> sent = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        if (to.getChannel().usesEmail()) attempt(email, "email", to, a, sent, errors);
        if (to.getChannel().usesMessages()) attempt(text, to.getPlatform().shortLabel() + " text", to, a, sent, errors);
        return new Delivery(sent, errors);
    }

    private static void attempt(Messenger m, String label, Member to, Assignment a,
                                List<String> sent, List<String> errors) {
        try {
            m.send(to, a);
            sent.add(label);
        } catch (Exception ex) {
            errors.add(label + " failed: " + ex.getMessage());
        }
    }
}
