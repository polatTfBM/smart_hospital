package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hastanın ilaç kullanımını işaretlediği form. */
@Getter
@Setter
public class MedicationLogForm {

    @NotNull(message = "İlaç seçin.")
    private Long itemId;

    @NotNull(message = "Kullanım durumunu seçin.")
    @Pattern(regexp = "Alındı|Atlandı", message = "Listeden bir kullanım durumu seçin.")
    private String status;

    @Size(max = 500, message = "Not en fazla 500 karakter olabilir.")
    private String notes;
}
