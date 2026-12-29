package com.polat.smarthospital.dto;

import java.time.LocalDateTime;

import com.polat.smarthospital.entity.ExaminationResult;

/** Ekranda gösterilen tetkik sonucu. */
public record ExaminationResultView(Long id, Long recordId, String examinationName, String examinationType,
                                    String resultValue, LocalDateTime resultDate, String notes) {

    public static ExaminationResultView from(ExaminationResult result) {
        return new ExaminationResultView(result.getResultId(), result.getMedicalRecord().getRecordId(),
                result.getExamination().getExaminationName(), result.getExamination().getExaminationType(),
                result.getResultValue(), result.getResultDate(), result.getNotes());
    }
}
