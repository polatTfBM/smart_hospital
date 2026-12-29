package com.polat.smarthospital.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Reçete detay ekranı: ilaçlar ve kullanım kayıtları. */
public record PrescriptionDetail(Long id, Long recordId, String patientName, String doctorName, String departmentName,
                                 LocalDateTime date, String notes, List<Item> items, List<UsageLog> logs) {

    /** Reçetedeki ilaç. */
    public record Item(Long id, String medicationName, String activeIngredient, String dosageForm, String dosage,
                       String frequency, short durationDays, String instructions) {
    }

    /** İlaç kullanım kaydı. */
    public record UsageLog(String medicationName, LocalDateTime takenAt, String status, String notes) {
    }
}
