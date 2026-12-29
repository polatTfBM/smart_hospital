package com.polat.smarthospital.security;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

/** Etkinleştirme kodunun biçimi: karıştırılan 0/O ve 1/I/L içermeyen 10 karakter, XXXXX-XXXXX. */
public final class ActivationCodeFormat {

    private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int HALF = 5;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\p{Z}\\p{Pd}]");
    private static final Pattern VALID = Pattern.compile("[" + ALPHABET + "]{" + 2 * HALF + "}");

    /** Hiçbir zaman üretilmeyen kod; biçimi bozuk girişler de aynı sürede karşılaştırılsın diye kullanılır. */
    private static final String NEVER_ISSUED = "0".repeat(2 * HALF);

    private ActivationCodeFormat() {
    }

    /** Ekranda gösterilecek yeni bir kod üretir. */
    public static String generate() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 2 * HALF; i++) {
            if (i == HALF) {
                code.append('-');
            }
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    /** Boşluk, tire ve küçük harf farkını giderir; özet her zaman bu halden hesaplanır. */
    public static String normalize(String input) {
        String code = SEPARATORS.matcher(input).replaceAll("").toUpperCase(Locale.ROOT);
        return VALID.matcher(code).matches() ? code : NEVER_ISSUED;
    }
}
