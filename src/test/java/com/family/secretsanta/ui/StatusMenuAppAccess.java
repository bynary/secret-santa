package com.family.secretsanta.ui;

import com.family.secretsanta.model.AppData;

import java.time.LocalDate;

/** Exposes package-private pieces of StatusMenuApp to tests in other packages. */
public final class StatusMenuAppAccess {
    private StatusMenuAppAccess() { }
    public static String statusLine(AppData d, LocalDate today) { return StatusMenuApp.statusLine(d, today); }
}
