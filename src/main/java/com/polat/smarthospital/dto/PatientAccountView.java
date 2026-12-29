package com.polat.smarthospital.dto;

import java.time.LocalDateTime;

import com.polat.smarthospital.enums.PatientAccountStatus;

/** Hasta detayında gösterilen hesap ve etkinleştirme kodu durumu; kodun kendisini içermez. */
public record PatientAccountView(PatientAccountStatus status, LocalDateTime expiresAt) {
}
