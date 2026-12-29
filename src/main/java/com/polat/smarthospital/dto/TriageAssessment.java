package com.polat.smarthospital.dto;

import java.util.List;

import com.polat.smarthospital.enums.TriageUrgency;

/**
 * Şikâyet değerlendirmesinin sonucu; tanı değildir.
 *
 * @param urgency    danışmaya iletilecekse öncelik, kendiliğinden yönlendirilebiliyorsa null
 * @param condition  belirtilere uyan olası durum, bulunamadıysa null
 * @param department önerilen bölüm adı, bulunamadıysa null
 * @param symptoms   metinde tanınan belirtiler
 * @param reason     kararın danışma görevlisine gösterilen gerekçesi
 */
public record TriageAssessment(TriageUrgency urgency, String condition, String department, List<String> symptoms,
                               String reason) {

    public boolean automatic() {
        return urgency == null;
    }
}
