package com.family.secretsanta.ui;

import com.family.secretsanta.core.LaunchAgent;
import com.family.secretsanta.model.AppData;
import com.family.secretsanta.store.DataStore;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame implements AppContext {
    private final DataStore store;
    private final FamilyPanel family;
    private final DrawPanel draw;
    private final HistoryPanel history;
    private final SettingsPanel settings;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, FestiveButton> tabs = new LinkedHashMap<>();
    private final JLabel footer = new JLabel();

    private Runnable onChange = () -> { };

    /**
     * @param menuBarApp true when the app lives in the menu bar: closing the window (or \u2318W) only hides it.
     */
    public MainFrame(DataStore store, boolean menuBarApp) {
        super("Family Secret Santa");
        this.store = store;
        setDefaultCloseOperation(menuBarApp ? HIDE_ON_CLOSE : EXIT_ON_CLOSE);
        if (menuBarApp) {
            KeyStroke closeKey = KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_W,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());
            getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(closeKey, "hide-window");
            getRootPane().getActionMap().put("hide-window", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { setVisible(false); }
            });
        }
        setIconImage(Decorations.icon(256));

        SnowPanel root = new SnowPanel(new BorderLayout());
        root.add(new HeaderPanel(), BorderLayout.NORTH);

        family = new FamilyPanel(this);
        draw = new DrawPanel(this);
        history = new HistoryPanel(this);
        settings = new SettingsPanel(this);
        content.setOpaque(false);
        addTab("family", "Family", family);
        addTab("draw", "This Year's Draw", draw);
        addTab("history", "History", history);
        addTab("settings", "Settings", settings);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        nav.setOpaque(false);
        tabs.values().forEach(nav::add);

        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.setBorder(new EmptyBorder(0, 28, 0, 28));
        middle.add(nav, BorderLayout.NORTH);
        middle.add(content, BorderLayout.CENTER);
        root.add(middle, BorderLayout.CENTER);

        footer.setFont(Theme.ui(Font.BOLD, 12f));
        footer.setForeground(Theme.PINE);
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setBorder(new EmptyBorder(30, 0, 10, 0));
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        refreshAll();
        select("family");
        setMinimumSize(new Dimension(1000, 720));
        setSize(1120, 800);
        setLocationRelativeTo(null);
    }

    private void addTab(String key, String label, JComponent panel) {
        FestiveButton b = key.equals("family") || key.equals("history") ? FestiveButton.red(label) : FestiveButton.green(label);
        b.addActionListener(e -> select(key));
        tabs.put(key, b);
        content.add(panel, key);
    }

    public void select(String key) {
        cards.show(content, key);
        tabs.forEach((k, b) -> b.setSelectedTab(k.equals(key)));
    }

    @Override public AppData data() { return store.data(); }
    @Override public DataStore store() { return store; }
    @Override public Window window() { return this; }

    @Override
    public void saveAndRefresh() {
        try {
            store.save();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Couldn't save your data: " + e.getMessage(), "Save failed",
                    JOptionPane.ERROR_MESSAGE);
        }
        refreshAll();
        onChange.run();
    }

    /** Called after every save, so the status menu can update. */
    public void setOnChange(Runnable r) { onChange = r; }

    public void refreshAll() {
        family.refresh();
        draw.refresh();
        history.refresh();
        settings.refresh();
        boolean auto = DataStore.isMac() && LaunchAgent.isInstalled();
        footer.setText((auto ? "Automatic November 1 delivery is ON" : "Automatic November 1 delivery is OFF (see Settings)")
                + "      •      Data: " + store.file());
    }
}
