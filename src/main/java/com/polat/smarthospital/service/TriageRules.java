package com.polat.smarthospital.service;

import java.util.List;
import java.util.Map;

/**
 * Yönlendirme kuralları; triage/rules.json dosyasından okunur.
 * İfadelerde kökler Türkçe karaktersiz yazılır, '|' seçenekleri ayırır, sondaki '$' tam sözcük ister,
 * '~' tek harf hatasını kabul eder.
 */
public record TriageRules(List<Warning> emergencies, List<Warning> serious, Map<String, Symptom> symptoms,
                          List<Condition> conditions) {

    /** Kendiliğinden yönlendirmeyi durduran belirti; bölüm belirsizse boştur. */
    public record Warning(String label, String department, List<String> phrases) {
    }

    public record Symptom(String label, List<String> phrases) {
    }

    /** Belirtilerin ağırlıklarıyla tanımlanan basit durum; maxDays aşılırsa danışma karar verir. */
    public record Condition(String name, String department, int maxDays, Map<String, Integer> weights) {
    }
}
