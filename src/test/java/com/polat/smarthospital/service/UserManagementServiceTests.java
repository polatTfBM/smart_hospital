package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;

import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.AccountRuleException;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientActivationCodeRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.RoleRepository;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.repository.UserRoleRepository;
import com.polat.smarthospital.security.AccountAccessChangedEvent;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Hesap yönetiminin koruma kurallarını veritabanı olmadan sınar. */
@ExtendWith(MockitoExtension.class)
class UserManagementServiceTests {

    private static final Long ACTOR_ID = 1L;
    private static final Long TARGET_ID = 2L;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private PatientActivationCodeRepository activationCodeRepository;
    @Mock
    private UserAccountService userAccountService;
    @Mock
    private ApplicationEventPublisher events;

    private UserManagementService service;

    @BeforeEach
    void setUp() {
        service = new UserManagementService(userRepository, roleRepository, userRoleRepository, patientRepository,
                doctorRepository, activationCodeRepository, userAccountService, passwordEncoder, events);
        lenient().when(roleRepository.findAndLockByRoleName("ADMIN")).thenReturn(Optional.of(role(RoleName.ADMIN)));
        lenient().when(roleRepository.findByRoleName(any()))
                .thenAnswer(call -> Optional.of(role(RoleName.valueOf(call.getArgument(0)))));
        lenient().when(userRoleRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void adminCannotRemoveOwnAccess() {
        User self = givenUser(ACTOR_ID, RoleName.ADMIN);
        givenOtherActiveAdmins(ACTOR_ID, 3);

        assertRule(() -> service.delete(ACTOR_ID, ACTOR_ID), "Kendi hesabınızı silemezsiniz.");
        assertRule(() -> service.deactivate(ACTOR_ID, ACTOR_ID), "Kendi hesabınızı pasifleştiremezsiniz.");
        assertRoleConflict(() -> service.update(ACTOR_ID, form(RoleName.RECEPTIONIST), ACTOR_ID));
        assertThat(self.isActive()).isTrue();
        verifyNoInteractions(events);
    }

    @Test
    void lastActiveAdminIsProtected() {
        User admin = givenUser(TARGET_ID, RoleName.ADMIN);
        givenOtherActiveAdmins(TARGET_ID, 0);

        assertRule(() -> service.delete(TARGET_ID, ACTOR_ID), "Son etkin yönetici hesabı silinemez.");
        assertRule(() -> service.deactivate(TARGET_ID, ACTOR_ID), "Son etkin yönetici hesabı pasifleştirilemez.");
        assertRoleConflict(() -> service.update(TARGET_ID, form(RoleName.RECEPTIONIST), ACTOR_ID));
        assertThat(admin.isActive()).isTrue();
        verify(userRepository, never()).delete(any());
    }

    @Test
    void anotherAdminCanBeDeactivatedAndLosesSessions() {
        User admin = givenUser(TARGET_ID, RoleName.ADMIN);
        givenOtherActiveAdmins(TARGET_ID, 1);

        service.deactivate(TARGET_ID, ACTOR_ID);

        assertThat(admin.isActive()).isFalse();
        verify(events).publishEvent(new AccountAccessChangedEvent(TARGET_ID));
    }

    @Test
    void doctorAccountKeepsItsRoleAndCannotBeDeleted() {
        givenUser(TARGET_ID, RoleName.DOCTOR);
        lenient().when(doctorRepository.findByUser_UserId(TARGET_ID)).thenReturn(Optional.of(new Doctor()));

        assertRoleConflict(() -> service.update(TARGET_ID, form(RoleName.ADMIN), ACTOR_ID));
        assertThatThrownBy(() -> service.delete(TARGET_ID, ACTOR_ID)).isInstanceOf(AccountRuleException.class)
                .hasMessageContaining("pasifleştirin");
        verify(userRepository, never()).delete(any());
    }

    @Test
    void linkedPatientAccountKeepsItsRole() {
        givenUser(TARGET_ID, RoleName.PATIENT);
        lenient().when(patientRepository.findByUser_UserId(TARGET_ID)).thenReturn(Optional.of(new Patient()));

        assertRoleConflict(() -> service.update(TARGET_ID, form(RoleName.RECEPTIONIST), ACTOR_ID));
    }

    @Test
    void doctorRoleCannotBeAssigned() {
        givenUser(TARGET_ID, RoleName.RECEPTIONIST);
        UserCreateForm create = new UserCreateForm();
        create.setRole(RoleName.DOCTOR);

        assertRoleConflict(() -> service.update(TARGET_ID, form(RoleName.DOCTOR), ACTOR_ID));
        assertRoleConflict(() -> service.create(create));
        verifyNoInteractions(userAccountService);
    }

    @Test
    void roleChangeReplacesRoleAndEndsSessions() {
        User user = givenUser(TARGET_ID, RoleName.RECEPTIONIST);

        service.update(TARGET_ID, form(RoleName.ADMIN), ACTOR_ID);

        assertThat(user.getUserRoles()).singleElement()
                .satisfies(userRole -> assertThat(userRole.getRole().getRoleName()).isEqualTo("ADMIN"));
        verify(events).publishEvent(new AccountAccessChangedEvent(TARGET_ID));
    }

    @Test
    void emailChangeAloneKeepsSessions() {
        User user = givenUser(TARGET_ID, RoleName.RECEPTIONIST);

        service.update(TARGET_ID, form(RoleName.RECEPTIONIST), ACTOR_ID);

        assertThat(user.getEmail()).isEqualTo("yeni@example.com");
        verifyNoInteractions(events);
    }

    @Test
    void duplicateEmailIsRejected() {
        givenUser(TARGET_ID, RoleName.RECEPTIONIST);
        lenient().when(userRepository.existsByEmailIgnoreCaseAndUserIdNot("yeni@example.com", TARGET_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(TARGET_ID, form(RoleName.RECEPTIONIST), ACTOR_ID))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("email"));
    }

    @Test
    void passwordChangeStoresHashAndEndsSessions() {
        User user = givenUser(TARGET_ID, RoleName.RECEPTIONIST);

        service.changePassword(TARGET_ID, "yeni-parola");

        assertThat(passwordEncoder.matches("yeni-parola", user.getPasswordHash())).isTrue();
        verify(events).publishEvent(new AccountAccessChangedEvent(TARGET_ID));
    }

    private User givenUser(Long id, RoleName roleName) {
        User user = new User();
        user.setUserId(id);
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role(roleName));
        user.getUserRoles().add(userRole);
        lenient().when(userRepository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private void givenOtherActiveAdmins(Long id, long count) {
        lenient().when(userRepository.countOtherActiveUsers("ADMIN", id)).thenReturn(count);
    }

    private static Role role(RoleName roleName) {
        Role role = new Role();
        role.setRoleName(roleName.name());
        return role;
    }

    private static UserForm form(RoleName role) {
        UserForm form = new UserForm();
        form.setEmail("yeni@example.com");
        form.setRole(role);
        return form;
    }

    private static void assertRule(ThrowingCallable action, String message) {
        assertThatThrownBy(action).isInstanceOf(AccountRuleException.class).hasMessage(message);
    }

    private static void assertRoleConflict(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(FieldConflictException.class,
                exception -> assertThat(exception.getField()).isEqualTo("role"));
    }
}
