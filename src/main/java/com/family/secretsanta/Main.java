package com.family.secretsanta;

import com.family.secretsanta.core.AutoRunner;
import com.family.secretsanta.store.AppLocks;
import com.family.secretsanta.store.DataStore;
import com.family.secretsanta.ui.Decorations;
import com.family.secretsanta.ui.MainFrame;
import com.family.secretsanta.ui.StatusMenuApp;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Entry point.
 * <ul>
 *   <li>(no flags): start in the menu bar and show a hint where to find it;</li>
 *   <li>{@code --background}: start in the menu bar silently (used at login);</li>
 *   <li>{@code --auto}: headless November 1 delivery (used by launchd);</li>
 *   <li>{@code --render-icon FILE}: write the app icon (used by the packaging script).</li>
 * </ul>
 * The window is shown only when chosen from the menu bar, or straight away if the system has no menu bar/tray.
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) throws Exception {
        List<String> a = Arrays.asList(args);
        if (a.contains("--auto")) {
            System.setProperty("java.awt.headless", "true");
            System.exit(AutoRunner.run(new DataStore(DataStore.defaultDir()), LocalDate.now()));
        }
        if (a.contains("--render-icon")) {
            String out = a.get(a.indexOf("--render-icon") + 1);
            System.setProperty("java.awt.headless", "true");
            ImageIO.write(Decorations.icon(1024), "png", new File(out));
            return;
        }
        boolean background = a.contains("--background");

        // A menu bar app: no Dock icon. Must be set before any AWT class loads.
        System.setProperty("apple.awt.UIElement", "true");
        System.setProperty("apple.awt.application.name", "Secret Santa");
        System.setProperty("apple.awt.application.appearance", "NSAppearanceNameAqua");

        DataStore store = new DataStore(DataStore.defaultDir());
        AppLocks.Held instance = AppLocks.tryInstance(store.dir());
        if (instance == null) {
            System.out.println("Secret Santa is already running; look for the gift in the menu bar.");
            return;
        }
        try (AppLocks.Held ignored = AppLocks.delivery(store.dir())) {
            store.load();   // waits for any background delivery that's mid-run, then reads its results
        }

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            if (StatusMenuApp.supported()) {
                try {
                    new StatusMenuApp(store, instance).start(!background);
                    return;
                } catch (Exception e) {
                    System.err.println("Menu bar unavailable, opening the window instead: " + e);
                }
            }
            MainFrame f = new MainFrame(store, false);   // no menu bar: behave like a normal windowed app
            f.setVisible(true);
        });
    }
}
