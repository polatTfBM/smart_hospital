package com.polat.smarthospital.exception;

/** Başka kayıtların bağlı olduğu bir kayıt silinmek istendiğinde fırlatılır. */
public class RecordInUseException extends RuntimeException {

    public RecordInUseException(String message) {
        super(message);
    }
}
