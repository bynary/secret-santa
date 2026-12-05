package com.family.secretsanta.messaging;

import com.family.secretsanta.model.Member;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Sends through the macOS Messages app with AppleScript. Falls back to SMS when the Mac is set up for
 * "Text Message Forwarding" from an iPhone and the recipient isn't on iMessage.
 * The first send triggers a one-time macOS prompt asking permission to control Messages.
 */
public class IMessageMessenger implements Messenger {
    private static final List<String> SCRIPT = List.of(
            "on run argv",
            "  set targetHandle to item 1 of argv",
            "  set theMessage to item 2 of argv",
            "  tell application \"Messages\"",
            "    try",
            "      set svc to 1st account whose service type = iMessage",
            "      send theMessage to participant targetHandle of svc",
            "    on error",
            "      set svc to 1st account whose service type = SMS",
            "      send theMessage to participant targetHandle of svc",
            "    end try",
            "  end tell",
            "end run");

    @Override
    public void send(Member to, String subject, String body) throws Exception {
        if (!System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            throw new IllegalStateException("iMessage is only available on macOS");
        }
        if (to.getPhone().isBlank()) throw new IllegalStateException(to.getName() + " has no phone / iMessage handle");
        var cmd = new java.util.ArrayList<String>();
        cmd.add("osascript");
        for (String line : SCRIPT) { cmd.add("-e"); cmd.add(line); }
        cmd.add(to.getPhone());
        cmd.add(subject + "\n\n" + body);
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (p.waitFor() != 0) throw new IllegalStateException("Messages app error: " + out);
    }
}
