package com.polat.smarthospital.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Muayene detay ekranı: kayıt, tanılar, tetkik sonuçları ve reçeteler. */
public record MedicalRecordDetail(MedicalRecordRow summary, String examinationNotes, List<DiagnosisLine> diagnoses,
                                  List<ExaminationResultView> results, List<PrescriptionLink> prescriptions) {

    /** Muayenede konulan tanı. */
    public record DiagnosisLine(Long diagnosisId, String code, String name, String notes) {
    }

    /** Muayeneye bağlı reçetenin bağlantısı. */
    public record PrescriptionLink(Long id, LocalDateTime date) {
    }
}
