package com.polat.smarthospital.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** {@link AccountPassword} kuralını uygular. */
public class AccountPasswordValidator implements ConstraintValidator<AccountPassword, String> {

    private static final int MIN_CHARACTERS = 8;
    private static final int MAX_BYTES = 72;

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        return password != null && !password.isBlank()
                && password.codePointCount(0, password.length()) >= MIN_CHARACTERS
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
