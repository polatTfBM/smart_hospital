package com.polat.smarthospital.exception;

import lombok.Getter;

/** Kullanıcı adı veya e-posta başka bir hesapta kayıtlıysa fırlatılır. */
@Getter
public class DuplicateAccountException extends RuntimeException {

    public static final String USERNAME = "username";
    public static final String EMAIL = "email";

    /** Çakışan form alanı: "username" ya da "email". */
    private final String field;

    public DuplicateAccountException(String field) {
        super(USERNAME.equals(field)
                ? "Bu kullanıcı adı zaten kullanılıyor."
                : "Bu e-posta adresi zaten kullanılıyor.");
        this.field = field;
    }
}
