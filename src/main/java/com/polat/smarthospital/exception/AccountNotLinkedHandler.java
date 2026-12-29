package com.polat.smarthospital.exception;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.ModelAndView;

/** Bağlantısı olmayan hesaba, hata sayfası yerine ne yapması gerektiğini anlatan sayfayı gösterir. */
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccountNotLinkedHandler {

    @ExceptionHandler(AccountNotLinkedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ModelAndView handle(AccountNotLinkedException exception) {
        return new ModelAndView("error/unlinked-account", "message", exception.getMessage());
    }
}
