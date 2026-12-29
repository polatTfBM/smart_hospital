package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;

/** Doktor çalışma aralığı ekleme ve güncelleme formu. */
@Getter
@Setter
public class ScheduleForm {

    @NotNull(message = "Doktor seçin.")
    private Long doctorId;

    @NotNull(message = "Tarih zorunludur.")
    @FutureOrPresent(message = "Geçmiş bir güne çalışma saati girilemez.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate workDate;

    @NotNull(message = "Başlangıç saati zorunludur.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime startTime;

    @NotNull(message = "Bitiş saati zorunludur.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime endTime;

    private boolean available = true;
}
