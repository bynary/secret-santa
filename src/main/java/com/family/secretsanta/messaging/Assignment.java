package com.family.secretsanta.messaging;

/**
 * Everything one Secret Santa needs to be told. Each channel and phone platform formats it differently
 * (see {@link MessageFormatter}).
 *
 * @param test true for a test message: it says it's a test and uses a pretend recipient
 */
public record Assignment(String giver, String recipient, int year, String wishList, String budget,
                         String exchangeDate, String note, String signature, String subject, boolean test) {

    /** The email subject, with {giver} and {year} filled in. */
    public String renderedSubject() {
        String s = subject.replace("{giver}", giver).replace("{year}", String.valueOf(year))
                .replace("{recipient}", "a secret"); // never put the match in a subject line
        return (test ? "[TEST] " : "") + "🎅 " + s;
    }
}
