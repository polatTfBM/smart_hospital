package com.polat.smarthospital.security;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Erişimi değişen hesabın açık oturumlarını sonlandırır. */
@Component
@RequiredArgsConstructor
public class AccountSessionTerminator {

    private final SessionRegistry sessionRegistry;

    /** Değişiklik kaydedildikten sonra çalışır; geri alınan işlem oturum kapatmaz. */
    @TransactionalEventListener
    public void onAccessChanged(AccountAccessChangedEvent event) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> principal instanceof AuthenticatedUser user
                        && user.getUserId().equals(event.userId()))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
