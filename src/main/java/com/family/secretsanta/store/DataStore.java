package com.family.secretsanta.store;

import com.family.secretsanta.model.AppData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Loads and saves the family data as JSON in ~/Library/Application Support/SecretSanta. */
public class DataStore {
    private final Path dir;
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private AppData data = new AppData();
    /** Modification time of the file when we last loaded or saved it. */
    private long stamp = -1;

    public DataStore(Path dir) {
        this.dir = dir;
        this.file = dir.resolve("secret-santa.json");
    }

    public static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase().contains("mac");
    }

    public static Path defaultDir() {
        String override = System.getProperty("secretsanta.home");
        if (override != null && !override.isBlank()) return Path.of(override);
        String home = System.getProperty("user.home");
        return isMac() ? Path.of(home, "Library", "Application Support", "SecretSanta")
                       : Path.of(home, ".secretsanta");
    }

    public Path dir() { return dir; }
    public Path file() { return file; }
    public AppData data() { return data; }

    public synchronized AppData load() throws IOException {
        if (Files.exists(file)) {
            AppData loaded = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8), AppData.class);
            data = loaded == null ? new AppData() : loaded;
        } else {
            data = new AppData();
        }
        stamp = currentStamp();
        return data;
    }

    public synchronized void save() throws IOException {
        Files.createDirectories(dir);
        Path tmp = dir.resolve("secret-santa.json.tmp");
        Files.writeString(tmp, gson.toJson(data), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        stamp = currentStamp();
    }

    /** True if another process (e.g. the November 1 background job) changed the file since we read it. */
    public synchronized boolean changedOnDisk() {
        return currentStamp() != stamp;
    }

    private long currentStamp() {
        try {
            return Files.exists(file) ? Files.getLastModifiedTime(file).toMillis() : -1;
        } catch (IOException e) {
            return -1;
        }
    }
}
