package com.polat.smarthospital.dto;

import java.util.Locale;

/** Arama metnini, Türkçe karakterlerden bağımsız LIKE kalıbına çevirir. */
public final class SearchText {

    /** Repository sorgularındaki translate çağrılarıyla aynı eşleme kullanılmalıdır. */
    public static final String FROM = "IİıĞğÜüŞşÖöÇç";
    public static final String TO = "iiigguussoocc";

    private SearchText() {
    }

    public static String toPattern(String text) {
        StringBuilder folded = new StringBuilder("%");
        for (char character : text.strip().toCharArray()) {
            int index = FROM.indexOf(character);
            char plain = index >= 0 ? TO.charAt(index) : character;
            // LIKE için özel olan karakterler düz metin sayılır.
            if (plain == '%' || plain == '_' || plain == '\\') {
                folded.append('\\');
            }
            folded.append(plain);
        }
        return folded.append('%').toString().toLowerCase(Locale.ROOT);
    }
}
