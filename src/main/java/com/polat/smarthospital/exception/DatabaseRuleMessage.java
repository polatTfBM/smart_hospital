package com.polat.smarthospital.exception;

import java.sql.SQLException;
import java.util.Optional;

/** Trigger ve prosedürlerin RAISE EXCEPTION ile verdiği Türkçe iş kuralı iletisini bulur. */
public final class DatabaseRuleMessage {

    /** PL/pgSQL içinde kod verilmeden yapılan RAISE EXCEPTION'ın SQLSTATE değeri. */
    private static final String RAISE_EXCEPTION = "P0001";

    private DatabaseRuleMessage() {
    }

    /** Hata bizim iş kurallarımızdan gelmiyorsa boş döner; diğer veritabanı iletileri ekrana taşınmaz. */
    public static Optional<String> find(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && RAISE_EXCEPTION.equals(sqlException.getSQLState()) && cause.getMessage() != null) {
                return Optional.of(clean(cause.getMessage()));
            }
        }
        return Optional.empty();
    }

    /** İletinin başındaki "ERROR: " önekini ve sonraki teknik satırları atar. */
    private static String clean(String message) {
        String firstLine = message.lines().findFirst().orElse(message);
        return firstLine.replaceFirst("^\\p{Lu}+: ", "").strip();
    }
}
