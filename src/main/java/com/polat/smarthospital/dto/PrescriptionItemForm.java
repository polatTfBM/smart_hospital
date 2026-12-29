package com.polat.smarthospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Reçetedeki ilaç satırı; bütün değerleri doktor girer, sistem doz önermez. */
@Getter
@Setter
public class PrescriptionItemForm {

    @NotNull(message = "İlaç seçin.")
    private Long medicationId;

    @NotBlank(message = "Doz zorunludur.")
    @Size(max = 50, message = "Doz en fazla 50 karakter olabilir.")
    private String dosage;

    @NotBlank(message = "Kullanım sıklığı zorunludur.")
    @Size(max = 50, message = "Kullanım sıklığı en fazla 50 karakter olabilir.")
    private String frequency;

    @NotNull(message = "Süre zorunludur.")
    @Min(value = 1, message = "Süre en az 1 gün olmalıdır.")
    @Max(value = 365, message = "Süre en fazla 365 gün olabilir.")
    private Integer durationDays;

    @Size(max = 500, message = "Talimat en fazla 500 karakter olabilir.")
    private String instructions;
}
