package com.polat.smarthospital.security;

import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Giriş sırasında kullanıcıyı kullanicilar, kullanici_rolleri ve roller tablolarından okur. */
@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        User user = userRepository.findWithRolesByUsername(username.strip())
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı."));
        List<RoleName> roles = user.getUserRoles().stream()
                .map(userRole -> RoleName.fromDatabase(userRole.getRole().getRoleName()))
                .flatMap(Optional::stream)
                .toList();
        return new AuthenticatedUser(user.getUserId(), user.getUsername(), user.getPasswordHash(),
                user.isActive(), roles);
    }
}
