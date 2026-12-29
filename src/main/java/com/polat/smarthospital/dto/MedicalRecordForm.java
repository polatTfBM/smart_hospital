package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Muayene kaydı ekleme ve güncelleme formu. */
@Getter
@Setter
public class MedicalRecordForm {

    @NotBlank(message = "Hastanın şikayetini yazın.")
    @Size(max = 2000, message = "Şikayet en fazla 2000 karakter olabilir.")
    private String symptoms;

    @Size(max = 4000, message = "Muayene notu en fazla 4000 karakter olabilir.")
    private String examinationNotes;

    private boolean followUpRequired;
}
