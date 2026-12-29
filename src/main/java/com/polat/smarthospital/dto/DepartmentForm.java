package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Bölüm ekleme ve güncelleme formu. */
@Getter
@Setter
public class DepartmentForm {

    @NotBlank(message = "Bölüm adı zorunludur.")
    @Size(max = 100, message = "Bölüm adı en fazla 100 karakter olabilir.")
    private String departmentName;

    @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.")
    private String description;
}
