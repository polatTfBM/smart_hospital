package com.polat.smarthospital.dto;

import com.polat.smarthospital.validation.AccountPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hastanede kaydı olan hastanın, danışmadan aldığı kodla hesabını açtığı form. */
@Getter
@Setter
public class PatientActivationForm {

    @NotNull(message = "T.C. kimlik no zorunludur.")
    @Pattern(regexp = "[0-9]{11}", message = "T.C. kimlik no 11 rakam olmalıdır.")
    private String nationalId;

    @NotBlank(message = "Etkinleştirme kodu zorunludur.")
    @Size(max = 50, message = "Etkinleştirme kodu en fazla 50 karakter olabilir.")
    private String code;

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir.")
    private String username;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi yazın.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @AccountPassword
    private String password;

    private String passwordRepeat;
}
