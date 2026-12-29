package com.polat.smarthospital.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Doktor ekleme formu; doktorla birlikte açılacak giriş hesabını da içerir. */
@Getter
@Setter
public class DoctorCreateForm extends DoctorForm {

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir.")
    private String username;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi girin.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    /** BCrypt yalnızca ilk 72 baytı kullandığı için üst sınır vardır. */
    @NotNull(message = "Geçici parola zorunludur.")
    @Size(min = 8, max = 72, message = "Geçici parola 8 ile 72 karakter arasında olmalıdır.")
    private String temporaryPassword;
}
