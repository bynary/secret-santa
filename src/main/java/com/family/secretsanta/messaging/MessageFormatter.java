package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member.Platform;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Festive layouts for each way a message can arrive:
 * <ul>
 *   <li><b>Email:</b> an HTML holiday card, plus a plain-text copy for mail apps that don't show HTML;</li>
 *   <li><b>iPhone:</b> a roomy, emoji-decorated iMessage;</li>
 *   <li><b>Android:</b> a compact emoji text, since long SMS/MMS get split or cut off;</li>
 *   <li><b>Basic phone:</b> plain-character SMS (no emoji or curly quotes, which basic phones show as boxes).</li>
 * </ul>
 */
public final class MessageFormatter {
    private MessageFormatter() { }

    // Emoji, spelled out so the source stays plain ASCII.
    private static final String TREE = "🎄", SPARKLE = "✨", SANTA = "🎅",
            GIFT = "🎁", MEMO = "📝", MONEY = "💰", CAL = "📅",
            SHH = "🤫", SNOW = "❄️", STAR = "⭐", TEST = "🧪",
            BELL = "🔔", DEER = "🦌";

    /** Turns a wish list typed one-per-line (or comma-separated) into items. */
    public static List<String> wishItems(String raw) {
        List<String> items = new ArrayList<>();
        if (raw == null || raw.isBlank()) return items;
        String[] parts = raw.contains("\n") ? raw.split("\\R") : raw.split(",");
        for (String p : parts) {
            String t = p.trim().replaceFirst("^[-*•]+\\s*", "").trim();
            if (!t.isEmpty()) items.add(t);
        }
        return items;
    }

    public static String text(Assignment a, Platform platform) {
        return switch (platform) {
            case IPHONE -> iphone(a);
            case ANDROID -> android(a);
            case BASIC -> basic(a);
        };
    }

    static String iphone(Assignment a) {
        StringBuilder b = new StringBuilder();
        if (a.test()) b.append(TEST).append(" TEST MESSAGE: just making sure Santa's sleigh can reach you. ")
                .append("This is NOT your real assignment!\n\n");
        b.append(TREE).append(SPARKLE).append(" SECRET SANTA ").append(a.year()).append(' ').append(SPARKLE).append(TREE)
                .append("\n\nHo ho ho, ").append(a.giver()).append("! ").append(SANTA)
                .append("\n\nThe elves checked their list twice… and you're the Secret Santa for:\n\n")
                .append(GIFT).append("  ").append(a.recipient().toUpperCase()).append("  ").append(GIFT).append("\n\n");
        List<String> items = wishItems(a.wishList());
        if (!items.isEmpty()) {
            b.append(MEMO).append(" Their wish list:\n");
            items.forEach(i -> b.append("   • ").append(i).append('\n'));
            b.append('\n');
        }
        if (!a.budget().isBlank()) b.append(MONEY).append(" Spending limit: ").append(a.budget()).append('\n');
        if (!a.exchangeDate().isBlank()) b.append(CAL).append(" Gift exchange: ").append(a.exchangeDate()).append('\n');
        if (!a.note().isBlank()) b.append('\n').append(SHH).append(' ').append(a.note()).append('\n');
        b.append('\n').append(SNOW).append(" Merry Christmas! ").append(SNOW);
        if (!a.signature().isBlank()) b.append("\n— ").append(a.signature());
        return b.toString();
    }

    static String android(Assignment a) {
        StringBuilder b = new StringBuilder();
        if (a.test()) b.append(TEST).append(" TEST: not your real assignment!\n");
        b.append(SANTA).append(" Secret Santa ").append(a.year()).append(' ').append(TREE).append('\n')
                .append("Ho ho ho, ").append(a.giver()).append("! You're the Secret Santa for ")
                .append(GIFT).append(' ').append(a.recipient()).append(' ').append(GIFT).append('\n');
        List<String> items = wishItems(a.wishList());
        if (!items.isEmpty()) b.append(MEMO).append(" Wish list: ").append(String.join(", ", items)).append('\n');
        List<String> details = new ArrayList<>();
        if (!a.budget().isBlank()) details.add(MONEY + " " + a.budget());
        if (!a.exchangeDate().isBlank()) details.add(CAL + " " + a.exchangeDate());
        if (!details.isEmpty()) b.append(String.join(" · ", details)).append('\n');
        if (!a.note().isBlank()) b.append(SHH).append(' ').append(a.note()).append('\n');
        b.append(STAR).append(" Merry Christmas!");
        if (!a.signature().isBlank()) b.append(" — ").append(a.signature());
        return b.toString();
    }

    static String basic(Assignment a) {
        StringBuilder b = new StringBuilder();
        if (a.test()) b.append("TEST MESSAGE - not your real assignment!\n");
        b.append("*** SECRET SANTA ").append(a.year()).append(" ***\n")
                .append("Ho ho ho, ").append(a.giver()).append("! You are the Secret Santa for: ")
                .append(a.recipient().toUpperCase()).append('\n');
        List<String> items = wishItems(a.wishList());
        if (!items.isEmpty()) b.append("Wish list: ").append(String.join(", ", items)).append('\n');
        List<String> details = new ArrayList<>();
        if (!a.budget().isBlank()) details.add("Limit: " + a.budget());
        if (!a.exchangeDate().isBlank()) details.add("Exchange: " + a.exchangeDate());
        if (!details.isEmpty()) b.append(String.join(" / ", details)).append('\n');
        if (!a.note().isBlank()) b.append(a.note()).append('\n');
        b.append("Merry Christmas!");
        if (!a.signature().isBlank()) b.append(" -").append(a.signature());
        return plainSms(b.toString());
    }

    /** Reduce to characters every phone can show: strip accents, straighten quotes, drop emoji. */
    static String plainSms(String s) {
        String t = s.replace('‘', '\'').replace('’', '\'').replace('“', '"').replace('”', '"')
                .replace("—", "-").replace("–", "-").replace("…", "...").replace("•", "-")
                .replace("€", "EUR").replace("£", "GBP");
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return t.replaceAll("[^\\x20-\\x7E\\n]", "").replaceAll(" {2,}", " ");
    }

    /** Plain-text part of the email, for mail apps that don't show HTML. */
    public static String emailText(Assignment a) { return iphone(a); }

    /** A holiday-card email. Table layout with inline styles so it holds up in Gmail, Outlook and Apple Mail. */
    public static String emailHtml(Assignment a) {
        StringBuilder wish = new StringBuilder();
        List<String> items = wishItems(a.wishList());
        if (!items.isEmpty()) {
            wish.append("<tr><td style=\"padding:4px 34px 0\">")
                .append("<p style=\"margin:0 0 6px;color:#1b6b45;font:bold 17px Georgia,serif\">")
                .append(MEMO).append(" Their wish list</p><ul style=\"margin:0;padding-left:22px;color:#2b2b2b;")
                .append("font:16px/1.6 Georgia,serif\">");
            items.forEach(i -> wish.append("<li>").append(esc(i)).append("</li>"));
            wish.append("</ul></td></tr>");
        }
        StringBuilder chips = new StringBuilder();
        if (!a.budget().isBlank()) chips.append(chip(MONEY + " Spending limit", a.budget()));
        if (!a.exchangeDate().isBlank()) chips.append(chip(CAL + " Gift exchange", a.exchangeDate()));
        String testBanner = !a.test() ? "" : """
                <tr><td style="padding:16px 34px 0"><div style="background:#fff4c2;border:2px dashed #c9931e;
                  border-radius:10px;padding:10px 14px;color:#6b4e00;font:bold 14px Arial,sans-serif;text-align:center">
                  %s TEST MESSAGE: just making sure Santa's sleigh can reach you. This is <u>not</u> your real assignment!
                </div></td></tr>""".formatted(TEST);
        String note = a.note().isBlank() ? "" : """
                <tr><td style="padding:18px 34px 0"><div style="background:#f3f8f1;border-left:5px solid #1b6b45;
                  border-radius:6px;padding:12px 16px;color:#2b2b2b;font:italic 15px/1.5 Georgia,serif">%s %s</div></td></tr>
                """.formatted(SHH, esc(a.note()));
        String sig = a.signature().isBlank() ? "" : "<br><span style=\"font-size:15px;color:#6b6b6b\">— "
                + esc(a.signature()) + "</span>";
        return """
            <!DOCTYPE html><html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width">
            <title>Secret Santa</title></head>
            <body style="margin:0;padding:0;background:#0f3d2e">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#0f3d2e">
            <tr><td align="center" style="padding:26px 12px">
              <div style="color:#ffffff;font-size:22px;letter-spacing:14px;padding-bottom:12px;opacity:.85">%s</div>
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:580px;
                     background:#fffdf7;border:4px solid #e8b53b;border-radius:18px;overflow:hidden">
                <tr><td style="height:16px;background-color:#b3202a;
                    background-image:repeating-linear-gradient(45deg,#b3202a 0 14px,#ffffff 14px 28px)"></td></tr>
                %s
                <tr><td align="center" style="padding:24px 34px 0;font-size:46px;line-height:1">%s</td></tr>
                <tr><td align="center" style="padding:8px 34px 0;color:#b3202a;
                    font:italic bold 36px Georgia,'Times New Roman',serif">Secret Santa %d</td></tr>
                <tr><td style="padding:20px 34px 0;color:#2b2b2b;font:17px/1.6 Georgia,serif">
                  <b>Ho ho ho, %s!</b> %s<br>The elves have checked their list twice, and this year
                  you'll be finding a gift for&hellip;</td></tr>
                <tr><td align="center" style="padding:18px 34px">
                  <table role="presentation" cellpadding="0" cellspacing="0" style="background:#b3202a;
                         border:3px dashed #e8b53b;border-radius:14px"><tr><td align="center" style="padding:16px 34px">
                    <div style="color:#ffe9a8;font:bold 13px Arial,sans-serif;letter-spacing:3px">%s YOUR GIFTEE %s</div>
                    <div style="color:#ffffff;font:bold 34px Georgia,serif;padding-top:6px">%s</div>
                  </td></tr></table></td></tr>
                %s
                <tr><td align="center" style="padding:18px 26px 0"><table role="presentation" cellpadding="0"
                    cellspacing="0"><tr>%s</tr></table></td></tr>
                %s
                <tr><td align="center" style="padding:26px 34px 10px;color:#b3202a;font:italic bold 24px Georgia,serif">
                  %s Merry Christmas! %s%s</td></tr>
                <tr><td align="center" style="padding:0 34px 20px;font-size:26px;letter-spacing:6px">%s</td></tr>
                <tr><td style="height:16px;background-color:#1b6b45;
                    background-image:repeating-linear-gradient(45deg,#1b6b45 0 14px,#ffffff 14px 28px)"></td></tr>
              </table>
              <div style="color:#cfe3d8;font:12px Arial,sans-serif;padding-top:14px">
                Sent by the Family Secret Santa elves. Shh, don't reply-all!</div>
            </td></tr></table></body></html>
            """.formatted(
                "❄ ❅ ❆ ❄ ❅ ❆ ❄",
                testBanner,
                TREE + SANTA + GIFT,
                a.year(),
                esc(a.giver()), SANTA,
                STAR, STAR, esc(a.recipient()),
                wish,
                chips,
                note,
                TREE, TREE, sig,
                BELL + DEER + STAR + DEER + BELL);
    }

    private static String chip(String label, String value) {
        return """
            <td style="padding:0 6px"><div style="background:#fff4d6;border:1px solid #e8b53b;border-radius:12px;
              padding:8px 16px;text-align:center"><div style="color:#8a6a10;font:bold 12px Arial,sans-serif">%s</div>
              <div style="color:#2b2b2b;font:bold 17px Georgia,serif">%s</div></div></td>""".formatted(label, esc(value));
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
