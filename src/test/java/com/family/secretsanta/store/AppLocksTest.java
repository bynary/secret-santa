package com.family.secretsanta.store;

import com.family.secretsanta.core.AutoRunner;
import com.family.secretsanta.model.Member;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AppLocksTest {

    private static Process holdInstanceLock(Path dir) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process p = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                LockHolder.class.getName(), dir.toString()).start();
        String line = new BufferedReader(new InputStreamReader(p.getInputStream())).readLine();
        assertEquals("locked", line);
        return p;
    }

    @Test
    void onlyOneAppInstanceAtATime(@TempDir Path dir) throws Exception {
        Process other = holdInstanceLock(dir);
        try {
            assertNull(AppLocks.tryInstance(dir), "second copy must not start");
        } finally {
            other.destroy();
            other.waitFor();
        }
        try (AppLocks.Held h = AppLocks.tryInstance(dir)) {
            assertNotNull(h, "free again once the first copy quits");
        }
    }

    @Test
    void backgroundJobStepsAsideWhileTheMenuBarAppRuns(@TempDir Path dir) throws Exception {
        DataStore store = new DataStore(dir);
        store.load();
        for (String n : List.of("Ann", "Bob", "Cat", "Dan")) store.data().getMembers().add(new Member(n));
        store.save();

        Process app = holdInstanceLock(dir);
        try {
            assertEquals(0, AutoRunner.run(store, LocalDate.of(2026, 11, 1)));
            assertNull(new DataStore(dir).load().draw(2026), "the running app does the draw, not the job");
        } finally {
            app.destroy();
            app.waitFor();
        }
        AutoRunner.run(store, LocalDate.of(2026, 11, 1));
        assertNotNull(new DataStore(dir).load().draw(2026), "with the app closed, the job delivers");
    }

    @Test
    void deliveryLockIsExclusive(@TempDir Path dir) throws Exception {
        try (AppLocks.Held first = AppLocks.tryDelivery(dir)) {
            assertNotNull(first);
            assertNull(AppLocks.tryDelivery(dir));
        }
        try (AppLocks.Held again = AppLocks.tryDelivery(dir)) {
            assertNotNull(again);
        }
    }

    @Test
    void noticesWhenAnotherProcessChangesTheFile(@TempDir Path dir) throws Exception {
        DataStore store = new DataStore(dir);
        store.load();
        store.save();
        assertFalse(store.changedOnDisk());
        Files.setLastModifiedTime(store.file(), FileTime.fromMillis(System.currentTimeMillis() + 5_000));
        assertTrue(store.changedOnDisk());
        store.load();
        assertFalse(store.changedOnDisk());
    }
}
