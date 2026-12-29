package com.polat.smarthospital.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Etkinleştirme kodunun biçimini ve yazım farklarının giderilmesini sınar. */
class ActivationCodeFormatTests {

    @Test
    void generatedCodesAreReadableAndDifferent() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String code = ActivationCodeFormat.generate();
            assertThat(code).matches("[2-9A-Z]{5}-[2-9A-Z]{5}").doesNotContainPattern("[01OIL]");
            codes.add(code);
        }
        assertThat(codes).hasSize(1000);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABCDE-FGH23", "abcde-fgh23", " abcdefgh23 ", "AbCdE FgH23", "ab cde\u2013fg\u00a0h23"})
    void spellingDifferencesDoNotMatter(String input) {
        assertThat(ActivationCodeFormat.normalize(input)).isEqualTo("ABCDEFGH23");
    }

    @Test
    void turkishLocaleDoesNotChangeTheResult() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(ActivationCodeFormat.normalize("qwert-yupas")).isEqualTo("QWERTYUPAS");
        } finally {
            Locale.setDefault(previous);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ABC", "ABCDE-FGH2", "ABCDE-FGH234", "ABCDE-FGH2I", "ABCDE-FGH2ı", "ABCDE_FGH23"})
    void malformedCodeNeverMatchesAnIssuedOne(String input) {
        assertThat(ActivationCodeFormat.normalize(input)).isEqualTo("0000000000");
    }
}
