package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Sends texts through the macOS Messages app with AppleScript.
 * <ul>
 *   <li>iPhone: sent over iMessage (falling back to SMS if iMessage fails);</li>
 *   <li>Android and basic phones: sent as SMS, which needs the iPhone's Text Message Forwarding turned on for this Mac.</li>
 * </ul>
 * The first send triggers a one-time macOS prompt asking permission to control Messages.
 */
public class TextMessenger implements Messenger {
    private static final List<String> SCRIPT = List.of(
            "on run argv",
            "  set targetHandle to item 1 of argv",
            "  set theMessage to item 2 of argv",
            "  set preferIMessage to (item 3 of argv) is \"imessage\"",
            "  tell application \"Messages\"",
            "    if preferIMessage then",
            "      try",
            "        set svc to 1st account whose service type = iMessage",
            "        send theMessage to participant targetHandle of svc",
            "        return",
            "      end try",
            "    end if",
            "    set svc to 1st account whose service type = SMS",
            "    send theMessage to participant targetHandle of svc",
            "  end tell",
            "end run");

    @Override
    public void send(Member to, Assignment a) throws Exception {
        if (!System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            throw new IllegalStateException("text messages can only be sent from a Mac");
        }
        if (to.getPhone().isBlank()) throw new IllegalStateException(to.getName() + " has no mobile number");
        Member.Platform platform = to.getPlatform();
        List<String> cmd = new ArrayList<>();
        cmd.add("osascript");
        for (String line : SCRIPT) { cmd.add("-e"); cmd.add(line); }
        cmd.add(to.getPhone());
        cmd.add(MessageFormatter.text(a, platform));
        cmd.add(platform == Member.Platform.IPHONE ? "imessage" : "sms");
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (p.waitFor() != 0) {
            if (platform != Member.Platform.IPHONE) {
                throw new IllegalStateException("couldn't send an SMS to " + platform.shortLabel() + ". To text "
                        + "non-iPhones from this Mac, turn on your iPhone's Settings > Messages > Text Message "
                        + "Forwarding for this Mac. (Messages said: " + out + ")");
            }
            throw new IllegalStateException("Messages app error: " + out);
        }
    }
}
