package com.family.secretsanta.core;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Calendar helpers for the gift-exchange season. */
public final class Season {
    private Season() { }

    public static LocalDate deliveryDate(int year) { return LocalDate.of(year, 11, 1); }

    public static LocalDate christmas(int year) { return LocalDate.of(year, 12, 25); }

    /** Messages go out from November 1 (with retries) through Christmas Day. */
    public static boolean inDeliveryWindow(LocalDate d) {
        return !d.isBefore(deliveryDate(d.getYear())) && !d.isAfter(christmas(d.getYear()));
    }

    public static long daysUntilChristmas(LocalDate today) {
        LocalDate xmas = christmas(today.getYear());
        if (today.isAfter(xmas)) xmas = christmas(today.getYear() + 1);
        return ChronoUnit.DAYS.between(today, xmas);
    }

    public static LocalDate nextDelivery(LocalDate today) {
        LocalDate d = deliveryDate(today.getYear());
        return today.isAfter(d) ? deliveryDate(today.getYear() + 1) : d;
    }
}
