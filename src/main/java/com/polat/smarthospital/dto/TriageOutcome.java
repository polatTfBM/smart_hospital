package com.polat.smarthospital.dto;

/**
 * Şikâyet gönderildikten sonra hastaya gösterilecek sonuç.
 *
 * @param suggestion önerilen randevu; başvuru danışmaya iletildiyse null
 */
public record TriageOutcome(TriageAssessment assessment, TriageSuggestion suggestion) {

    public boolean forwarded() {
        return suggestion == null;
    }
}
