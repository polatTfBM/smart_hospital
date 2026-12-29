package com.polat.smarthospital.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hastanın şikâyet formu. */
@Getter
@Setter
public class TriageForm {

    public static final String SEVERE = "Şiddetli";

    @NotNull(message = "Şikâyetinizi yazın.")
    @Size(min = 5, max = 500, message = "Şikâyetinizi 5 ile 500 karakter arasında yazın.")
    private String complaint;

    @NotNull(message = "Şikâyetin süresini yazın.")
    @Min(value = 0, message = "Süre 0 veya daha büyük olmalıdır.")
    @Max(value = 3650, message = "Süre en fazla 3650 gün olabilir.")
    private Integer durationDays;

    @NotNull(message = "Şikâyetin şiddetini seçin.")
    @Pattern(regexp = "Hafif|Orta|Şiddetli", message = "Listeden bir şiddet seçin.")
    private String severity;
}
