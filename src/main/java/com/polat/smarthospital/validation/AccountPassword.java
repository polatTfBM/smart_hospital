package com.polat.smarthospital.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/** Hesap parolası kuralı: en az 8 karakter, BCrypt sınırı nedeniyle UTF-8 olarak en çok 72 bayt. */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AccountPasswordValidator.class)
public @interface AccountPassword {

    String message() default "Parola en az 8 karakter olmalı ve 72 baytı aşmamalıdır.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
