package com.polat.smarthospital.dto;

import com.polat.smarthospital.validation.AccountPassword;

import lombok.Getter;
import lombok.Setter;

/** Yöneticinin bir hesaba yeni geçici parola belirlediği form. */
@Getter
@Setter
public class PasswordForm {

    @AccountPassword
    private String password;

    private String passwordRepeat;
}
