package com.polat.smarthospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Doktor güncelleme formu. */
@Getter
@Setter
public class DoctorForm {

    @NotBlank(message = "Ad zorunludur.")
    @Size(max = 50, message = "Ad en fazla 50 karakter olabilir.")
    private String firstName;

    @NotBlank(message = "Soyad zorunludur.")
    @Size(max = 50, message = "Soyad en fazla 50 karakter olabilir.")
    private String lastName;

    @NotNull(message = "Bölüm seçin.")
    private Long departmentId;

    @NotBlank(message = "Uzmanlık zorunludur.")
    @Size(max = 100, message = "Uzmanlık en fazla 100 karakter olabilir.")
    private String specialization;

    /** İsteğe bağlıdır; boş bırakılabilir. */
    @Pattern(regexp = "|[0-9+() -]{7,20}", message = "Geçerli bir telefon numarası girin.")
    private String phone;
}
