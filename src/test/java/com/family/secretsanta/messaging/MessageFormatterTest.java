package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member.Platform;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageFormatterTest {

    private static Assignment a(boolean test) {
        return new Assignment("Zoë", "Uncle <Mike>", 2026, "Fuzzy socks\n- Mystery novel\n\n• Cocoa",
                "$50", "Christmas Day", "It’s a secret — shh!", "Santa's Workshop",
                "Your {year} Secret Santa assignment", test);
    }

    @Test
    void wishListAcceptsLinesOrCommas() {
        assertEquals(List.of("Fuzzy socks", "Mystery novel", "Cocoa"), MessageFormatter.wishItems(a(false).wishList()));
        assertEquals(List.of("a", "b"), MessageFormatter.wishItems(" a , b,"));
        assertTrue(MessageFormatter.wishItems("  ").isEmpty());
    }

    @Test
    void everyFormatNamesTheGifteeAndGiver() {
        for (Platform p : Platform.values()) {
            String t = MessageFormatter.text(a(false), p).toUpperCase();
            assertTrue(t.contains("UNCLE <MIKE>"), p + ": " + t);
            assertTrue(t.contains("ZO"), p.toString());
            assertTrue(t.contains("MYSTERY NOVEL"), p.toString());
            assertTrue(t.contains("$50"), p.toString());
        }
        String html = MessageFormatter.emailHtml(a(false));
        assertTrue(html.contains("Uncle &lt;Mike&gt;"), "HTML-escaped");
        assertFalse(html.contains("<Mike>"));
        assertTrue(html.contains("<li>Mystery novel</li>"));
    }

    @Test
    void iphoneIsFestiveAndRoomy() {
        String t = MessageFormatter.text(a(false), Platform.IPHONE);
        assertTrue(t.contains("🎄"), "has a tree emoji");
        assertTrue(t.contains("• Fuzzy socks"), "bulleted wish list");
        assertTrue(t.length() > MessageFormatter.text(a(false), Platform.ANDROID).length(), "Android is compact");
    }

    @Test
    void basicPhoneGetsPlainCharactersOnly() {
        String t = MessageFormatter.text(a(false), Platform.BASIC);
        assertTrue(t.chars().allMatch(c -> c == '\n' || (c >= 0x20 && c <= 0x7E)), t);
        assertTrue(t.contains("Ho ho ho, Zoe!"), "accent stripped, not dropped");
        assertTrue(t.contains("It's a secret - shh!"), "quotes and dashes straightened");
        assertTrue(t.length() < 320, "fits in a couple of SMS segments: " + t.length());
    }

    @Test
    void testMessagesAreClearlyMarked() {
        for (Platform p : Platform.values()) {
            assertTrue(MessageFormatter.text(a(true), p).toUpperCase().contains("TEST"), p.toString());
            assertFalse(MessageFormatter.text(a(false), p).toUpperCase().contains("TEST"), p.toString());
        }
        assertTrue(MessageFormatter.emailHtml(a(true)).contains("TEST MESSAGE"));
        assertTrue(a(true).renderedSubject().startsWith("[TEST]"));
        assertEquals("🎅 Your 2026 Secret Santa assignment", a(false).renderedSubject());
    }
}
