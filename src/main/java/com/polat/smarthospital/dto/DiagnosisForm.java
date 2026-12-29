package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Tanı ekleme ve güncelleme formu. */
@Getter
@Setter
public class DiagnosisForm {

    @NotBlank(message = "Tanı kodu zorunludur.")
    @Size(max = 30, message = "Tanı kodu en fazla 30 karakter olabilir.")
    private String diagnosisCode;

    @NotBlank(message = "Tanı adı zorunludur.")
    @Size(max = 150, message = "Tanı adı en fazla 150 karakter olabilir.")
    private String diagnosisName;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.")
    private String description;
}
