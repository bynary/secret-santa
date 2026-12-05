package com.family.secretsanta.store;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;

/**
 * Stores the SMTP password. On macOS it lives in the login Keychain (via the {@code security} tool);
 * elsewhere it falls back to an owner-only file in the data directory.
 */
public class SecretStore {
    private static final String SERVICE = "Family Secret Santa SMTP";
    private final Path fallbackFile;

    public SecretStore(Path dataDir) { this.fallbackFile = dataDir.resolve(".smtp-password"); }

    public String getPassword(String account) {
        if (account == null || account.isBlank()) return "";
        try {
            if (DataStore.isMac()) {
                Process p = new ProcessBuilder("security", "find-generic-password",
                        "-a", account, "-s", SERVICE, "-w").redirectErrorStream(false).start();
                String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                return p.waitFor() == 0 ? out : "";
            }
            return Files.exists(fallbackFile) ? Files.readString(fallbackFile).trim() : "";
        } catch (IOException | InterruptedException e) {
            return "";
        }
    }

    public void setPassword(String account, String password) throws IOException {
        if (account == null || account.isBlank()) return;
        if (DataStore.isMac()) {
            run(List.of("security", "add-generic-password", "-U", "-a", account, "-s", SERVICE,
                    "-l", SERVICE, "-w", password));
        } else {
            Files.createDirectories(fallbackFile.getParent());
            Files.writeString(fallbackFile, password);
            try {
                Files.setPosixFilePermissions(fallbackFile, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) { }
        }
    }

    private static void run(List<String> cmd) throws IOException {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (p.waitFor() != 0) throw new IOException("Keychain error: " + out.trim());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }
}
