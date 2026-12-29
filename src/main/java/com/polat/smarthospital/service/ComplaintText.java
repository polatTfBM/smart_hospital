package com.polat.smarthospital.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.polat.smarthospital.dto.SearchText;

/**
 * Hastanın yazdığı metinde belirti arar.
 * Türkçe ekler için sözcük köküne bakar, "yok" gibi olumsuzlukları dikkate alır ve '~' işaretli köklerde tek harf hatasını kabul eder.
 */
final class ComplaintText {

    /** İfadenin iki sözcüğü arasına girebilecek en fazla sözcük sayısı. */
    private static final int MAX_GAP = 2;
    private static final Set<String> NEGATIONS = Set.of("yok", "yoktu", "degil", "olmadi", "hissetmiyorum");

    private final List<List<String>> sentences;

    ComplaintText(String text) {
        this.sentences = Arrays.stream(fold(text).split("[.;!?\\r\\n]+"))
                .map(sentence -> Arrays.stream(sentence.split("[^a-z0-9]+")).filter(word -> !word.isEmpty()).toList())
                .filter(words -> !words.isEmpty())
                .toList();
    }

    boolean containsAny(List<String> phrases) {
        return phrases.stream().anyMatch(this::contains);
    }

    private boolean contains(String phrase) {
        String[] stems = phrase.split(" ");
        return sentences.stream().anyMatch(words -> {
            for (int start = 0; start < words.size(); start++) {
                if (matchesFrom(words, start, stems, 0)) {
                    return true;
                }
            }
            return false;
        });
    }

    /** position'daki sözcük stems[index] ile, devamı da kalan köklerle eşleşiyor mu? */
    private static boolean matchesFrom(List<String> words, int position, String[] stems, int index) {
        if (!matchesWord(words.get(position), stems[index])) {
            return false;
        }
        if (index == stems.length - 1) {
            return !isNegated(words, position);
        }
        int last = Math.min(words.size() - 1, position + 1 + MAX_GAP);
        for (int next = position + 1; next <= last; next++) {
            if (matchesFrom(words, next, stems, index + 1)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesWord(String word, String alternatives) {
        return Arrays.stream(alternatives.split("\\|")).anyMatch(stem -> {
            if (stem.endsWith("$")) {
                return word.equals(stem.substring(0, stem.length() - 1));
            }
            boolean typoAllowed = stem.endsWith("~");
            String root = typoAllowed ? stem.substring(0, stem.length() - 1) : stem;
            if (word.startsWith(root)) {
                // "ağrımıyor" gibi olumsuz çekim, belirtinin olmadığını söyler.
                String suffix = word.substring(root.length());
                return !suffix.startsWith("miyor") && !suffix.startsWith("muyor");
            }
            return typoAllowed && hasOneTypo(word, root);
        });
    }

    private static boolean isNegated(List<String> words, int position) {
        int next = position + 1;
        if (next < words.size() && "hic".equals(words.get(next))) {
            next++;
        }
        return next < words.size() && NEGATIONS.contains(words.get(next));
    }

    /** Sözcüğün başı, kökten tek harf (eksik, fazla ya da yanlış) farklıysa true. */
    private static boolean hasOneTypo(String word, String stem) {
        int same = 0;
        while (same < stem.length() && same < word.length() && word.charAt(same) == stem.charAt(same)) {
            same++;
        }
        // İlk iki harf aynı olmalıdır; yoksa ilgisiz sözcükler eşleşir.
        if (same < 2) {
            return false;
        }
        String wordRest = word.substring(same);
        String stemRest = stem.substring(same);
        return !wordRest.isEmpty() && (wordRest.startsWith(stemRest.substring(1))
                || wordRest.substring(1).startsWith(stemRest)
                || wordRest.substring(1).startsWith(stemRest.substring(1)));
    }

    private static String fold(String text) {
        StringBuilder folded = new StringBuilder();
        for (char character : text.toCharArray()) {
            int index = SearchText.FROM.indexOf(character);
            folded.append(index >= 0 ? SearchText.TO.charAt(index) : character);
        }
        // Şapkalı harfler (şikâyet) de düz harfe çevrilir.
        return folded.toString().toLowerCase(Locale.ROOT).replace('â', 'a').replace('î', 'i').replace('û', 'u');
    }
}
