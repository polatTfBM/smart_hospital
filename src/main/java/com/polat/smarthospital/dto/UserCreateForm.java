package com.polat.smarthospital.dto;

import com.polat.smarthospital.validation.AccountPassword;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hesap açma formu. */
@Getter
@Setter
public class UserCreateForm extends UserForm {

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir.")
    private String username;

    @AccountPassword
    private String password;

    private String passwordRepeat;
}
