package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Muayeneye tanı ekleme formu. */
@Getter
@Setter
public class RecordDiagnosisForm {

    @NotNull(message = "Eklenecek tanıyı seçin.")
    private Long diagnosisId;

    @Size(max = 500, message = "Tanı notu en fazla 500 karakter olabilir.")
    private String notes;
}
