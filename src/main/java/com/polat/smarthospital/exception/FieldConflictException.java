package com.polat.smarthospital.exception;

import lombok.Getter;

/** Benzersiz olması gereken bir form alanı başka kayıtta kullanıldığında fırlatılır. */
@Getter
public class FieldConflictException extends RuntimeException {

    private final String field;

    public FieldConflictException(String field, String message) {
        super(message);
        this.field = field;
    }
}
