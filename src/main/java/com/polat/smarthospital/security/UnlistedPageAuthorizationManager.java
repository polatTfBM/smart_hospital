package com.polat.smarthospital.security;

import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * SecurityConfig içinde kuralı olmayan adresler için karar verir.
 * Adres gerçek bir sayfaya gidiyorsa reddeder (403), böyle bir sayfa yoksa
 * giriş yapmış kullanıcının 404 sayfasını görmesine izin verir.
 */
@Component
public class UnlistedPageAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final RequestMappingHandlerMapping handlerMapping;
    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

    public UnlistedPageAuthorizationManager(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
        this.handlerMapping = handlerMapping;
    }

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication,
                                         RequestAuthorizationContext context) {
        return new AuthorizationDecision(
                trustResolver.isAuthenticated(authentication.get()) && !isExistingPage(context));
    }

    private boolean isExistingPage(RequestAuthorizationContext context) {
        try {
            return handlerMapping.getHandler(context.getRequest()) != null;
        } catch (Exception exception) {
            // Adres var ama yöntem ya da biçim uymuyor: güvenli tarafta kalınır.
            return true;
        }
    }
}
