package com.polat.smarthospital.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;

/** Hasta ekleme ve güncelleme formu. */
@Getter
@Setter
public class PatientForm {

    @NotBlank(message = "Ad zorunludur.")
    @Size(max = 50, message = "Ad en fazla 50 karakter olabilir.")
    private String firstName;

    @NotBlank(message = "Soyad zorunludur.")
    @Size(max = 50, message = "Soyad en fazla 50 karakter olabilir.")
    private String lastName;

    @NotNull(message = "T.C. kimlik no zorunludur.")
    @Pattern(regexp = "[0-9]{11}", message = "T.C. kimlik no 11 rakam olmalıdır.")
    private String nationalId;

    @NotNull(message = "Doğum tarihi zorunludur.")
    @PastOrPresent(message = "Doğum tarihi ileri bir tarih olamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @NotNull(message = "Cinsiyet seçin.")
    @Pattern(regexp = "Erkek|Kadın|Diğer", message = "Listeden bir cinsiyet seçin.")
    private String gender;

    @NotBlank(message = "Telefon zorunludur.")
    @Pattern(regexp = "[0-9+() -]{7,20}", message = "Geçerli bir telefon numarası girin.")
    private String phone;

    @Email(message = "Geçerli bir e-posta adresi girin.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @Size(max = 500, message = "Adres en fazla 500 karakter olabilir.")
    private String address;
}
