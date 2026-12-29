package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;

/** Randevu alma ve düzenleme formu; hastanın kendi ekranında patientId oturumdan belirlenir. */
@Getter
@Setter
public class AppointmentForm {

    public static final int MAX_REASON = 500;

    private Long patientId;

    /** Randevu bir şikâyet başvurusundan açılıyorsa başvurunun kimliği. */
    private Long requestId;

    @NotNull(message = "Doktor seçin.")
    private Long doctorId;

    @NotNull(message = "Tarih seçin.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull(message = "Saat seçin.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime time;

    @NotNull(message = "Öncelik seçin.")
    private Long priorityId;

    /** Yalnızca düzenlemede kullanılır; yeni randevunun durumunu prosedür verir. */
    private Long statusId;

    @Size(max = MAX_REASON, message = "Randevu sebebi en fazla 500 karakter olabilir.")
    private String reason;
}
