package com.polat.smarthospital.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.polat.smarthospital.dto.TriageAssessment;
import com.polat.smarthospital.dto.TriageForm;
import com.polat.smarthospital.enums.TriageUrgency;
import com.polat.smarthospital.service.TriageRules.Condition;
import com.polat.smarthospital.service.TriageRules.Warning;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

/**
 * Şikâyeti kurallarla değerlendirir ve bölüm önerir. Tanı koymaz.
 * Sıra: acil belirti, ciddi belirti veya risk, sonra belirti puanı. Emin olunamayan her durum danışmaya gider.
 */
@Component
@RequiredArgsConstructor
public class SymptomAnalyzer {

    /** Bir durumun önerilebilmesi için gereken en düşük belirti puanı. */
    private static final int MIN_SCORE = 3;
    private static final int ADULT_AGE = 18;
    private static final String PEDIATRICS = "Çocuk Sağlığı ve Hastalıkları";
    private static final String DENTISTRY = "Ağız ve Diş Sağlığı";

    private final TriageRules rules;

    /** @param age hastanın yaşı (yıl) */
    public TriageAssessment analyze(TriageForm form, int age) {
        ComplaintText text = new ComplaintText(form.getComplaint());
        List<Warning> emergencies = find(text, rules.emergencies());
        List<Warning> serious = find(text, rules.serious());
        Set<String> found = new LinkedHashSet<>();
        rules.symptoms().forEach((key, symptom) -> {
            if (text.containsAny(symptom.phrases())) {
                found.add(key);
            }
        });
        Optional<Condition> best = rules.conditions().stream()
                .filter(condition -> score(condition, found) >= MIN_SCORE)
                .max(Comparator.comparingInt(condition -> score(condition, found)));
        String department = departmentFor(age, serious.stream().map(Warning::department).filter(Objects::nonNull).findFirst()
                .or(() -> best.map(Condition::department)).orElse(null));
        Result result = new Result(best.map(Condition::name).orElse(null), department,
                found.stream().map(key -> rules.symptoms().get(key).label()).toList());

        if (!emergencies.isEmpty()) {
            return result.forStaff(TriageUrgency.EMERGENCY, "Acil olabilecek belirti: " + labels(emergencies) + ".");
        }
        if (!serious.isEmpty()) {
            return result.forStaff(TriageUrgency.SERIOUS, "Değerlendirme gerektiren belirti: " + labels(serious) + ".");
        }
        if (age < 1) {
            return result.forStaff(TriageUrgency.SERIOUS, "Hasta bir yaşından küçük.");
        }
        if (TriageForm.SEVERE.equals(form.getSeverity())) {
            return result.forStaff(TriageUrgency.SERIOUS, "Hasta şikâyetini şiddetli olarak belirtti.");
        }
        if (best.isEmpty()) {
            return result.forStaff(TriageUrgency.UNCERTAIN, "Şikâyet bilinen basit durumlardan biriyle eşleşmedi.");
        }
        if (hasRival(best.get(), found)) {
            return result.forStaff(TriageUrgency.UNCERTAIN, "Belirtiler birden fazla bölüme uyuyor.");
        }
        if (form.getDurationDays() > best.get().maxDays()) {
            return result.forStaff(TriageUrgency.SERIOUS,
                    "Şikâyet beklenenden uzun sürmüş (" + form.getDurationDays() + " gün).");
        }
        return result.automatic();
    }

    /** Başka bölümden bir durum aynı puandaysa veya açıkta kalan belirtileri tek başına açıklıyorsa karar verilmez. */
    private boolean hasRival(Condition best, Set<String> found) {
        int bestScore = score(best, found);
        Set<String> unexplained = new LinkedHashSet<>(found);
        unexplained.removeAll(best.weights().keySet());
        return rules.conditions().stream()
                .filter(condition -> !condition.department().equals(best.department()))
                .anyMatch(condition -> score(condition, found) >= bestScore
                        || score(condition, unexplained) >= MIN_SCORE);
    }

    private static int score(Condition condition, Set<String> found) {
        return condition.weights().entrySet().stream()
                .filter(weight -> found.contains(weight.getKey())).mapToInt(Map.Entry::getValue).sum();
    }

    private static List<Warning> find(ComplaintText text, List<Warning> warnings) {
        return warnings.stream().filter(warning -> text.containsAny(warning.phrases())).toList();
    }

    /** 18 yaşından küçükler, diş şikâyeti dışında çocuk hastalıklarına yönlendirilir. */
    private static String departmentFor(int age, String department) {
        return department != null && age < ADULT_AGE && !DENTISTRY.equals(department) ? PEDIATRICS : department;
    }

    private static String labels(List<Warning> warnings) {
        return String.join(", ", warnings.stream().map(Warning::label).toList());
    }

    private record Result(String condition, String department, List<String> symptoms) {

        TriageAssessment automatic() {
            return new TriageAssessment(null, condition, department, symptoms, "");
        }

        TriageAssessment forStaff(TriageUrgency urgency, String reason) {
            return new TriageAssessment(urgency, condition, department, symptoms, reason);
        }
    }
}
