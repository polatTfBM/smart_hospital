package com.polat.smarthospital.exception;

/** Giriş hesabı bir doktor veya hasta kaydına bağlı değilse fırlatılır. */
public class AccountNotLinkedException extends RuntimeException {

    public AccountNotLinkedException(String message) {
        super(message);
    }
}
