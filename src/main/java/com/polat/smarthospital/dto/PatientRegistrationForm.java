package com.polat.smarthospital.dto;

import com.polat.smarthospital.validation.AccountPassword;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hastanın kendi hesabını açtığı form; hasta alanlarının kuralları {@link PatientForm} ile aynıdır. */
@Getter
@Setter
public class PatientRegistrationForm extends PatientForm {

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir.")
    private String username;

    @AccountPassword
    private String password;

    private String passwordRepeat;

    /** Hasta kaydında isteğe bağlı olan e-posta, giriş hesabı için zorunludur. */
    @Override
    @NotBlank(message = "E-posta zorunludur.")
    public String getEmail() {
        return super.getEmail();
    }
}
