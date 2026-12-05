package com.family.secretsanta.store;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Cross-process locks in the data folder, so the menu bar app and the headless launchd job never deliver twice
 * or overwrite each other's changes.
 * <ul>
 *   <li>{@code instance.lock}: held for its whole life by the running menu bar app (one copy at a time).</li>
 *   <li>{@code delivery.lock}: held while anyone draws names or sends the November 1 messages.</li>
 * </ul>
 */
public final class AppLocks {
    private AppLocks() { }

    /** A held lock; close to release. */
    public record Held(FileChannel channel, FileLock lock) implements AutoCloseable {
        @Override public void close() {
            try { lock.release(); } catch (IOException ignored) { }
            try { channel.close(); } catch (IOException ignored) { }
        }
    }

    private static FileChannel open(Path dir, String name) throws IOException {
        Files.createDirectories(dir);
        return FileChannel.open(dir.resolve(name), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }

    private static Held tryLock(Path dir, String name) throws IOException {
        FileChannel ch = open(dir, name);
        try {
            FileLock l = ch.tryLock();
            if (l != null) return new Held(ch, l);
        } catch (OverlappingFileLockException ignored) { }
        ch.close();
        return null;
    }

    /** For the menu bar app: claim the single running instance. Null if another copy is already running. */
    public static Held tryInstance(Path dir) throws IOException { return tryLock(dir, "instance.lock"); }

    /**
     * For the headless job only (call from a separate process): is the menu bar app running?
     * Never call this inside the app itself; on macOS, closing a second handle would drop the app's own lock.
     */
    public static boolean isAppRunning(Path dir) throws IOException {
        Held h = tryInstance(dir);
        if (h == null) return true;
        h.close();
        return false;
    }

    /** Waits until no one else is delivering. */
    public static Held delivery(Path dir) throws IOException {
        FileChannel ch = open(dir, "delivery.lock");
        return new Held(ch, ch.lock());
    }

    /** Null if a delivery is already in progress elsewhere. */
    public static Held tryDelivery(Path dir) throws IOException { return tryLock(dir, "delivery.lock"); }
}
