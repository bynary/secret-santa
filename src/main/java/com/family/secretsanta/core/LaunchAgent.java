package com.family.secretsanta.core;

import com.family.secretsanta.Main;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-user launchd jobs:
 * <ul>
 *   <li><b>Automatic delivery</b> ({@value #LABEL}): runs the app headlessly ({@code --auto}) every day at the chosen
 *   hour and at login. It only acts between November 1 and Christmas and only messages people who haven't been
 *   told, so everyone hears on November 1 and anyone missed is retried the next day. If the menu bar app is running,
 *   the job leaves the work to the app.</li>
 *   <li><b>Open at login</b> ({@value #LOGIN_LABEL}): starts the menu bar app quietly ({@code --background}) when
 *   you log in.</li>
 * </ul>
 */
public final class LaunchAgent {
    public static final String LABEL = "com.family.secretsanta.autodeliver";
    public static final String LOGIN_LABEL = "com.family.secretsanta.menubar";

    private LaunchAgent() { }

    private static Path agentsDir() { return Path.of(System.getProperty("user.home"), "Library", "LaunchAgents"); }

    public static Path plistPath() { return agentsDir().resolve(LABEL + ".plist"); }

    public static Path loginPlistPath() { return agentsDir().resolve(LOGIN_LABEL + ".plist"); }

    private static Path logFile() throws IOException {
        Path log = Path.of(System.getProperty("user.home"), "Library", "Logs", "SecretSanta.log");
        Files.createDirectories(log.getParent());
        return log;
    }

    // ---- automatic November 1 delivery ----

    public static boolean isInstalled() { return Files.exists(plistPath()); }

    public static void install(int hour) throws IOException {
        Path plist = plistPath();
        Files.createDirectories(plist.getParent());
        String extra = """
                  <key>StartCalendarInterval</key>
                  <dict><key>Hour</key><integer>%d</integer><key>Minute</key><integer>0</integer></dict>
                  <key>RunAtLoad</key><true/>
                """.formatted(hour);
        Files.writeString(plist, plist(LABEL, launchCommand("--auto"), extra));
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

    // ---- open the menu bar app at login ----

    public static boolean isLoginItemInstalled() { return Files.exists(loginPlistPath()); }

    /**
     * Writes the login job; launchd picks it up at the next login. It isn't loaded now: the app is already
     * running, and loading or unloading it here could start a second copy or stop this one.
     */
    public static void installLoginItem() throws IOException {
        Path plist = loginPlistPath();
        Files.createDirectories(plist.getParent());
        String extra = """
                  <key>RunAtLoad</key><true/>
                  <key>LimitLoadToSessionType</key><string>Aqua</string>
                  <key>ProcessType</key><string>Interactive</string>
                """;
        Files.writeString(plist, plist(LOGIN_LABEL, launchCommand("--background"), extra));
    }

    public static void uninstallLoginItem() throws IOException {
        Files.deleteIfExists(loginPlistPath());
    }

    // ---- helpers ----

    private static String plist(String label, List<String> command, String extra) throws IOException {
        StringBuilder args = new StringBuilder();
        for (String a : command) args.append("    <string>").append(xml(a)).append("</string>\n");
        String log = xml(logFile().toString());
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                <plist version="1.0">
                <dict>
                  <key>Label</key><string>%s</string>
                  <key>ProgramArguments</key>
                  <array>
                %s  </array>
                %s  <key>StandardOutPath</key><string>%s</string>
                  <key>StandardErrorPath</key><string>%s</string>
                </dict>
                </plist>
                """.formatted(label, args, extra, log, log);
    }

    /** The command that re-launches this same app with {@code flag}. */
    static List<String> launchCommand(String flag) {
        List<String> cmd = new ArrayList<>();
        String appLauncher = System.getProperty("jpackage.app-path");   // set inside a jpackage'd .app
        if (appLauncher != null && !appLauncher.isBlank()) {
            cmd.add(appLauncher);
        } else {
            cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            cmd.add("-Dapple.awt.UIElement=true");
            cmd.add("-jar");
            try {
                cmd.add(Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
            } catch (Exception e) {
                throw new IllegalStateException("Can't locate the application jar", e);
            }
        }
        cmd.add(flag);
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
