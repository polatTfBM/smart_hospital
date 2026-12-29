package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** Kendiliğinden yönlendirilen hastaya önerilen doktor ve en yakın boş saat. */
public record TriageSuggestion(Long doctorId, String doctorName, String specialization, Long departmentId,
                               String departmentName, LocalDate date, String dateLabel, LocalTime time,
                               Long priorityId) {
}
