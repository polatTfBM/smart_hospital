package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.repository.RoleRepository;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.repository.UserRoleRepository;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Hesap açma kurallarını veritabanı olmadan sınar. */
@ExtendWith(MockitoExtension.class)
class UserAccountServiceTests {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    private UserAccountService service;

    @BeforeEach
    void setUp() {
        service = new UserAccountService(userRepository, roleRepository, userRoleRepository, passwordEncoder);
    }

    @Test
    void storesOnlyPasswordHash() {
        Role role = new Role();
        role.setRoleName("DOCTOR");
        when(roleRepository.findByRoleName("DOCTOR")).thenReturn(Optional.of(role));

        User user = service.createAccount(" doktor ", "doktor@example.com", "Gizli-123", RoleName.DOCTOR);

        assertThat(user.getUsername()).isEqualTo("doktor");
        assertThat(user.getPasswordHash()).isNotEqualTo("Gizli-123");
        assertThat(passwordEncoder.matches("Gizli-123", user.getPasswordHash())).isTrue();
        assertThat(user.getUserRoles()).singleElement()
                .satisfies(userRole -> assertThat(userRole.getRole()).isSameAs(role));
    }

    @Test
    void reportsWhichFieldIsDuplicate() {
        when(userRepository.existsByUsernameIgnoreCase("dolu")).thenReturn(true);
        when(userRepository.existsByUsernameIgnoreCase("bos")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("dolu@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createAccount("dolu", "a@example.com", "p", RoleName.DOCTOR))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("username"));
        assertThatThrownBy(() -> service.createAccount("bos", "dolu@example.com", "p", RoleName.DOCTOR))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("email"));
        verify(userRepository, never()).save(any());
    }
}
