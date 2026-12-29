package com.polat.smarthospital.exception;

/** Hesap işlemi bir koruma kuralına takıldığında fırlatılır; iletisi kullanıcıya gösterilir. */
public class AccountRuleException extends RuntimeException {

    public AccountRuleException(String message) {
        super(message);
    }
}
