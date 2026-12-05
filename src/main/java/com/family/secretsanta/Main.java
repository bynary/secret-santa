package com.family.secretsanta;

import com.family.secretsanta.core.AutoRunner;
import com.family.secretsanta.store.DataStore;
import com.family.secretsanta.ui.Decorations;
import com.family.secretsanta.ui.MainFrame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public final class Main {
    private Main() { }

    public static void main(String[] args) throws Exception {
        List<String> a = Arrays.asList(args);
        if (a.contains("--auto")) {                       // launched by launchd
            System.setProperty("java.awt.headless", "true");
            System.exit(AutoRunner.run(new DataStore(DataStore.defaultDir()), LocalDate.now()));
        }
        if (a.contains("--render-icon")) {               // used by the macOS packaging script
            String out = a.get(a.indexOf("--render-icon") + 1);
            System.setProperty("java.awt.headless", "true");
            ImageIO.write(Decorations.icon(1024), "png", new File(out));
            return;
        }

        System.setProperty("apple.awt.application.name", "Secret Santa");
        System.setProperty("apple.awt.application.appearance", "NSAppearanceNameAqua");
        DataStore store = new DataStore(DataStore.defaultDir());
        store.load();

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(Decorations.icon(512));
            }
            MainFrame f = new MainFrame(store);
            f.setVisible(true);
            SwingUtilities.invokeLater(f::seasonCheck);
        });
    }
}
