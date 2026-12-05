package com.family.secretsanta.ui;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.store.DataStore;

/** What the screens need from the main window. */
public interface AppContext {
    AppData data();
    DataStore store();
    /** Persist and refresh every screen. Shows an error dialog on failure. */
    void saveAndRefresh();
    java.awt.Window window();
}
