package com.family.secretsanta.core;

import com.family.secretsanta.messaging.EmailMessenger;
import com.family.secretsanta.messaging.IMessageMessenger;
import com.family.secretsanta.messaging.Messenger;
import com.family.secretsanta.model.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;

/** Composes and sends each giver their assignment, recording who has been notified. */
public class NotificationService {

    public record Result(String giverName, boolean ok, String detail) { }

    private final Messenger email;
    private final Messenger imessage;

    public NotificationService(Messenger email, Messenger imessage) {
        this.email = email;
        this.imessage = imessage;
    }

    public static NotificationService create(Settings s, String smtpPassword) {
        return new NotificationService(new EmailMessenger(s, smtpPassword), new IMessageMessenger());
    }

    /** Sends to every giver in {@code draw} matching {@code which}; marks successes as notified. */
    public List<Result> send(AppData data, Draw draw, Predicate<String> which) {
        List<Result> results = new ArrayList<>();
        Settings s = data.getSettings();
        for (Map.Entry<String, String> e : draw.getPairs().entrySet()) {
            if (!which.test(e.getKey())) continue;
            Optional<Member> giver = data.find(e.getKey());
            Optional<Member> recipient = data.find(e.getValue());
            if (giver.isEmpty() || recipient.isEmpty()) {
                results.add(new Result(data.nameOf(e.getKey()), false, "member no longer exists"));
                continue;
            }
            String subject = render(s.getSubject(), giver.get(), recipient.get(), s, draw.getYear());
            String body = render(s.getMessageTemplate(), giver.get(), recipient.get(), s, draw.getYear());
            List<String> sent = new ArrayList<>();
            List<String> errors = new ArrayList<>();
            Member.Channel ch = giver.get().getChannel();
            if (ch.usesEmail()) attempt(email, "email", giver.get(), subject, body, sent, errors);
            if (ch.usesMessages()) attempt(imessage, "iMessage", giver.get(), subject, body, sent, errors);
            if (!sent.isEmpty()) {
                draw.getNotified().put(e.getKey(),
                        LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + " via " + String.join(" + ", sent));
            }
            String detail = sent.isEmpty() ? String.join("; ", errors)
                    : "sent via " + String.join(" + ", sent) + (errors.isEmpty() ? "" : " (" + String.join("; ", errors) + ")");
            results.add(new Result(giver.get().getName(), !sent.isEmpty(), detail));
        }
        return results;
    }

    private static void attempt(Messenger m, String label, Member to, String subject, String body,
                                List<String> sent, List<String> errors) {
        try {
            m.send(to, subject, body);
            sent.add(label);
        } catch (Exception ex) {
            errors.add(label + " failed: " + ex.getMessage());
        }
    }

    public static String render(String template, Member giver, Member recipient, Settings s, int year) {
        String wish = recipient.getWishList().isBlank() ? ""
                : "Their wish list / gift ideas:\n" + recipient.getWishList() + "\n\n";
        return template
                .replace("{giver}", giver.getName())
                .replace("{recipient}", recipient.getName())
                .replace("{year}", String.valueOf(year))
                .replace("{budget}", s.getBudget())
                .replace("{exchangeDate}", s.getExchangeDate())
                .replace("{wishlist}", wish);
    }
}
