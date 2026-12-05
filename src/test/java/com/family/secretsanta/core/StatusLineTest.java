package com.family.secretsanta.core;

import com.family.secretsanta.model.AppData;
import com.family.secretsanta.model.Draw;
import com.family.secretsanta.ui.StatusMenuAppAccess;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatusLineTest {
    @Test
    void describesTheSeason() {
        AppData d = new AppData();
        assertEquals("Names go out Nov 1", StatusMenuAppAccess.statusLine(d, LocalDate.of(2026, 6, 1)));
        assertEquals("2026: names not drawn yet", StatusMenuAppAccess.statusLine(d, LocalDate.of(2026, 11, 5)));
        Draw draw = new Draw(2026, Map.of("a", "b", "b", "c", "c", "a"), "");
        d.getDraws().put(2026, draw);
        draw.getNotified().put("a", "x");
        assertEquals("2026: 1 of 3 told", StatusMenuAppAccess.statusLine(d, LocalDate.of(2026, 11, 5)));
        draw.getNotified().put("b", "x");
        draw.getNotified().put("c", "x");
        assertEquals("2026: everyone has been told ✔", StatusMenuAppAccess.statusLine(d, LocalDate.of(2026, 11, 5)));
    }
}
