package com.polat.smarthospital.exception;

import lombok.extern.slf4j.Slf4j;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Beklenmeyen hataları 500 sayfasına çevirir.
 * Hata iletisi hasta bilgisi içerebileceği için loga yalnızca hatanın türü ve yeri yazılır.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleUnexpected(Exception exception) throws Exception {
        if (hasOwnHttpStatus(exception)) {
            throw exception;
        }
        StackTraceElement[] trace = exception.getStackTrace();
        log.error("Beklenmeyen hata: {} ({})", exception.getClass().getName(),
                trace.length > 0 ? trace[0] : "konum bilinmiyor");
        return "error/500";
    }

    /** 403, 404 gibi kendi durum kodu olan hatalar Spring'in kendi akışına bırakılır. */
    private boolean hasOwnHttpStatus(Exception exception) {
        return exception instanceof AccessDeniedException
                || exception instanceof AuthenticationException
                || exception instanceof ErrorResponse
                || AnnotatedElementUtils.hasAnnotation(exception.getClass(), ResponseStatus.class);
    }
}
