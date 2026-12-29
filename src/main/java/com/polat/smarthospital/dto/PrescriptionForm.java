package com.polat.smarthospital.dto;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Reçete formu; birden fazla ilaç satırı içerir. */
@Getter
@Setter
public class PrescriptionForm {

    @Size(max = 1000, message = "Reçete notu en fazla 1000 karakter olabilir.")
    private String notes;

    @Valid
    @NotEmpty(message = "Reçetede en az bir ilaç olmalıdır.")
    @Size(max = 20, message = "Bir reçetede en fazla 20 ilaç olabilir.")
    private List<PrescriptionItemForm> items = new ArrayList<>();
}
