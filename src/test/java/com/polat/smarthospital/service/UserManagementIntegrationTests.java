package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.dto.UserDetailView;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.dto.UserListQuery;
import com.polat.smarthospital.dto.UserView;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hesap yönetimini gerçek PostgreSQL üzerinde dener.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@Transactional
class UserManagementIntegrationTests {

    private static final Long ACTOR_ID = -1L;
    private static final String NATIONAL_ID = "99999999980";

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private UserManagementService service;
    @Autowired
    private PatientService patientService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void patientAccountIsLinkedOnceAndPatientSurvivesDeletion() {
        Long patientId = createPatient();
        Long userId = service.create(form("a", RoleName.PATIENT, NATIONAL_ID));
        refresh();

        UserDetailView detail = service.getDetail(userId);
        assertThat(detail.patientId()).isEqualTo(patientId);
        assertThat(detail.roleLocked()).isTrue();
        assertFieldConflict(() -> service.create(form("b", RoleName.PATIENT, NATIONAL_ID)), "nationalId");

        service.delete(userId, ACTOR_ID);
        refresh();
        assertThatThrownBy(() -> service.getDetail(userId)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(patientRepository.findById(patientId).orElseThrow().getUser()).isNull();
    }

    @Test
    void unknownPatientOpensNoAccount() {
        assertFieldConflict(() -> service.create(form("a", RoleName.PATIENT, NATIONAL_ID)), "nationalId");
        assertFieldConflict(() -> service.create(form("a", RoleName.PATIENT, "")), "nationalId");
        assertThat(userRepository.existsByUsernameIgnoreCase(tag + "a")).isFalse();
    }

    @Test
    void roleChangeToPatientLinksRecord() {
        Long patientId = createPatient();
        Long userId = service.create(form("a", RoleName.RECEPTIONIST, null));
        refresh();

        UserForm update = service.getForm(userId);
        update.setRole(RoleName.PATIENT);
        update.setNationalId(NATIONAL_ID);
        service.update(userId, update, ACTOR_ID);
        refresh();

        UserDetailView detail = service.getDetail(userId);
        assertThat(detail.account().roles()).containsExactly(RoleName.PATIENT);
        assertThat(detail.patientId()).isEqualTo(patientId);
    }

    @Test
    void emailUniquenessIgnoresOwnRecord() {
        service.create(form("a", RoleName.RECEPTIONIST, null));
        Long userId = service.create(form("b", RoleName.RECEPTIONIST, null));

        UserForm update = service.getForm(userId);
        update.setEmail(update.getEmail().toUpperCase(Locale.ROOT));
        service.update(userId, update, ACTOR_ID);

        update.setEmail(tag + "a@example.com");
        assertThatThrownBy(() -> service.update(userId, update, ACTOR_ID))
                .isInstanceOf(DuplicateAccountException.class);
    }

    @Test
    void searchFiltersByRoleAndStatus() {
        Long receptionist = service.create(form("a", RoleName.RECEPTIONIST, null));
        Long admin = service.create(form("b", RoleName.ADMIN, null));
        service.deactivate(receptionist, ACTOR_ID);

        assertThat(search("", "")).extracting(UserView::id).containsExactly(receptionist, admin);
        assertThat(search("ADMIN", "")).extracting(UserView::id).containsExactly(admin);
        assertThat(search("", "inactive")).extracting(UserView::id).containsExactly(receptionist);
        assertThat(search("ADMIN", "inactive")).isEmpty();
    }

    @Test
    void listReadsRolesWithoutQueryPerUser() {
        for (String suffix : List.of("a", "b", "c", "d", "e")) {
            service.create(form(suffix, RoleName.RECEPTIONIST, null));
        }
        refresh();
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        try {
            assertThat(search("", "")).hasSize(5)
                    .allSatisfy(user -> assertThat(user.roles()).containsExactly(RoleName.RECEPTIONIST));
            assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(3);
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    private List<UserView> search(String role, String status) {
        return service.search(new UserListQuery(tag, role, status, null, null, null)).getContent();
    }

    private Long createPatient() {
        PatientForm form = new PatientForm();
        form.setFirstName("Deneme");
        form.setLastName("Hasta");
        form.setNationalId(NATIONAL_ID);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        return patientService.create(form);
    }

    private UserCreateForm form(String suffix, RoleName role, String nationalId) {
        UserCreateForm form = new UserCreateForm();
        form.setUsername(tag + suffix);
        form.setEmail(tag + suffix + "@example.com");
        form.setPassword("deneme-parolasi");
        form.setPasswordRepeat("deneme-parolasi");
        form.setRole(role);
        form.setNationalId(nationalId);
        return form;
    }

    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }

    private static void assertFieldConflict(ThrowingCallable action, String field) {
        assertThatThrownBy(action).isInstanceOfSatisfying(FieldConflictException.class,
                exception -> assertThat(exception.getField()).isEqualTo(field));
    }
}
