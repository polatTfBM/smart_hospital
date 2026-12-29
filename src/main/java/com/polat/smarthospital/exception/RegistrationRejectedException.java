package com.polat.smarthospital.exception;

/**
 * Çevrimiçi kayıt, kimlik numarası veya e-posta kullanıldığı için reddedildiğinde fırlatılır.
 * Hangisinin kayıtlı olduğu bilerek belirtilmez.
 */
public class RegistrationRejectedException extends RuntimeException {

    public RegistrationRejectedException() {
        super("Çevrimiçi kayıt reddedildi.");
    }
}
