package com.polat.smarthospital.security;

import com.polat.smarthospital.enums.RoleName;

import java.util.Collection;

import lombok.Getter;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Oturumdaki kullanıcı; kendi kayıtlarını bulabilmek için users.user_id değerini taşır. */
@Getter
public class AuthenticatedUser extends User {

    private final Long userId;

    public AuthenticatedUser(Long userId, String username, String passwordHash, boolean active,
                             Collection<RoleName> roles) {
        super(username, passwordHash, active, true, true, true,
                roles.stream().map(role -> new SimpleGrantedAuthority(role.getAuthority())).toList());
        this.userId = userId;
    }
}
