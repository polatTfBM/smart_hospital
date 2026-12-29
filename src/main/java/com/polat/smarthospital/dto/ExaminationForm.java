package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Tetkik ekleme ve güncelleme formu. */
@Getter
@Setter
public class ExaminationForm {

    @NotBlank(message = "Tetkik adı zorunludur.")
    @Size(max = 120, message = "Tetkik adı en fazla 120 karakter olabilir.")
    private String examinationName;

    @NotBlank(message = "Tür zorunludur.")
    @Size(max = 50, message = "Tür en fazla 50 karakter olabilir.")
    private String examinationType;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.")
    private String description;
}
