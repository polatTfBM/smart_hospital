package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Tarihleri tarayıcı dilinden bağımsız olarak Türkçe yazar. */
public final class DateLabels {

    private static final DateTimeFormatter WITH_DAY =
            DateTimeFormatter.ofPattern("dd.MM.yyyy EEEE", Locale.forLanguageTag("tr"));

    private DateLabels() {
    }

    /** Örnek: 04.01.2027 Pazartesi. */
    public static String withDay(LocalDate date) {
        return WITH_DAY.format(date);
    }
}
