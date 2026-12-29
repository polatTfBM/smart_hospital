package com.polat.smarthospital.dto;

import java.time.LocalDateTime;

/** Reçete listesindeki satır. */
public record PrescriptionRow(Long id, LocalDateTime date, String patientName, String doctorName, long itemCount) {
}
