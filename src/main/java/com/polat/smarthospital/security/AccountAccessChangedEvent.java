package com.polat.smarthospital.security;

/** Hesabın parolası, rolü veya durumu değiştiğinde ya da hesap silindiğinde yayımlanır. */
public record AccountAccessChangedEvent(Long userId) {
}
