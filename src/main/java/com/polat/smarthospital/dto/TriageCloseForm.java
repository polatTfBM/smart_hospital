package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Danışmanın başvuruyu randevusuz kapatma formu; not hastaya gösterilir. */
@Getter
@Setter
public class TriageCloseForm {

    @NotBlank(message = "Hastaya gösterilecek notu yazın.")
    @Size(max = 500, message = "Not en fazla 500 karakter olabilir.")
    private String note;
}
