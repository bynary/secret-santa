package com.family.secretsanta.core;

import com.family.secretsanta.Main;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Installs a per-user launchd job that runs the app headlessly ({@code --auto}) every day at the chosen hour
 * and at login. The headless run only acts between November 1 and Christmas and only messages people who
 * haven't been told yet, so in practice everyone hears on November 1, and anyone missed (Mac asleep,
 * no network) is retried the next day.
 */
public final class LaunchAgent {
    public static final String LABEL = "com.family.secretsanta.autodeliver";

    private LaunchAgent() { }

    public static Path plistPath() {
        return Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", LABEL + ".plist");
    }

    public static boolean isInstalled() { return Files.exists(plistPath()); }

    public static void install(int hour) throws IOException {
        Path plist = plistPath();
        Files.createDirectories(plist.getParent());
        Path log = Path.of(System.getProperty("user.home"), "Library", "Logs", "SecretSanta.log");
        Files.createDirectories(log.getParent());
        StringBuilder args = new StringBuilder();
        for (String a : launchCommand()) args.append("    <string>").append(xml(a)).append("</string>\n");
        String content = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                <plist version="1.0">
                <dict>
                  <key>Label</key><string>%s</string>
                  <key>ProgramArguments</key>
                  <array>
                %s  </array>
                  <key>StartCalendarInterval</key>
                  <dict><key>Hour</key><integer>%d</integer><key>Minute</key><integer>0</integer></dict>
                  <key>RunAtLoad</key><true/>
                  <key>StandardOutPath</key><string>%s</string>
                  <key>StandardErrorPath</key><string>%s</string>
                </dict>
                </plist>
                """.formatted(LABEL, args, hour, xml(log.toString()), xml(log.toString()));
        Files.writeString(plist, content);
        launchctl("unload", plist.toString());
        launchctl("load", "-w", plist.toString());
    }

    public static void uninstall() throws IOException {
        Path plist = plistPath();
        if (Files.exists(plist)) {
            launchctl("unload", "-w", plist.toString());
            Files.delete(plist);
        }
    }

    /** The command that re-launches this same app in headless mode. */
    static List<String> launchCommand() {
        List<String> cmd = new ArrayList<>();
        String appLauncher = System.getProperty("jpackage.app-path");   // set inside a jpackage'd .app
        if (appLauncher != null && !appLauncher.isBlank()) {
            cmd.add(appLauncher);
        } else {
            cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            cmd.add("-jar");
            try {
                cmd.add(Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
            } catch (Exception e) {
                throw new IllegalStateException("Can't locate the application jar", e);
            }
        }
        cmd.add("--auto");
        return cmd;
    }

    private static void launchctl(String... args) {
        List<String> cmd = new ArrayList<>(List.of("launchctl"));
        cmd.addAll(List.of(args));
        try {
            new ProcessBuilder(cmd).redirectErrorStream(true).start().waitFor();
        } catch (IOException | InterruptedException ignored) { }
    }

    private static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
