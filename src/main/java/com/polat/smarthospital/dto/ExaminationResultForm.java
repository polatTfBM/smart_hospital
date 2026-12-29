package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Muayeneye tetkik sonucu ekleme formu. */
@Getter
@Setter
public class ExaminationResultForm {

    @NotNull(message = "Tetkik seçin.")
    private Long examinationId;

    @NotBlank(message = "Tetkik sonucunu yazın.")
    @Size(max = 1000, message = "Sonuç en fazla 1000 karakter olabilir.")
    private String resultValue;

    @Size(max = 500, message = "Sonuç notu en fazla 500 karakter olabilir.")
    private String notes;
}
