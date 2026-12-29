package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** İlaç ekleme ve güncelleme formu. */
@Getter
@Setter
public class MedicationForm {

    @NotBlank(message = "İlaç adı zorunludur.")
    @Size(max = 150, message = "İlaç adı en fazla 150 karakter olabilir.")
    private String medicationName;

    @NotBlank(message = "Etken madde zorunludur.")
    @Size(max = 150, message = "Etken madde en fazla 150 karakter olabilir.")
    private String activeIngredient;

    @NotBlank(message = "Form zorunludur.")
    @Size(max = 50, message = "Form en fazla 50 karakter olabilir.")
    private String dosageForm;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.")
    private String description;
}
