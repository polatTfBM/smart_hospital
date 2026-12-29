package com.polat.smarthospital.service;

import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.repository.RoleRepository;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.repository.UserRoleRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

/** Kullanıcı hesabı açma işlemleri. */
@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Hesabı verilen rolle açar ve kaydedilmiş kullanıcıyı döndürür.
     * Çağıranın transaction'ına katılır; çağıran geri alınırsa hesap da açılmaz.
     *
     * @throws DuplicateAccountException kullanıcı adı veya e-posta kullanılıyorsa
     */
    @Transactional
    public User createAccount(String username, String email, String rawPassword, RoleName roleName) {
        Assert.hasText(username, "Kullanıcı adı boş olamaz.");
        Assert.hasText(email, "E-posta boş olamaz.");
        Assert.hasText(rawPassword, "Parola boş olamaz.");

        String normalizedUsername = username.strip();
        String normalizedEmail = email.strip();
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateAccountException(DuplicateAccountException.USERNAME);
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateAccountException(DuplicateAccountException.EMAIL);
        }
        Role role = roleRepository.findByRoleName(roleName.name())
                .orElseThrow(() -> new IllegalStateException("roller tablosunda rol yok: " + roleName));

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        userRepository.save(user);

        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        userRoleRepository.save(userRole);
        user.getUserRoles().add(userRole);
        return user;
    }

    /** Sistemde en az bir yönetici hesabı olup olmadığını söyler. */
    @Transactional(readOnly = true)
    public boolean hasAdministrator() {
        return userRoleRepository.existsByRoleRoleName(RoleName.ADMIN.name());
    }
}
