package com.polat.smarthospital.service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.polat.smarthospital.dto.RoleView;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.dto.UserDetailView;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.dto.UserListQuery;
import com.polat.smarthospital.dto.UserView;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.AccountRuleException;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientActivationCodeRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.RoleRepository;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.repository.UserRoleRepository;
import com.polat.smarthospital.security.AccountAccessChangedEvent;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Yöneticinin hesap işlemleri ve koruma kuralları.
 * actorId, işlemi yapan yöneticinin users.user_id değeridir.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserManagementService {

    /** Ekrandan verilebilen roller; doktor hesabı doktor kaydıyla birlikte açılır. */
    public static final List<RoleName> ASSIGNABLE_ROLES =
            List.of(RoleName.ADMIN, RoleName.RECEPTIONIST, RoleName.PATIENT);

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"u.username"},
            "email", new String[] {"u.email"},
            "status", new String[] {"u.active", "u.username"},
            "createdAt", new String[] {"u.createdAt", "u.userId"});

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final PatientActivationCodeRepository activationCodeRepository;
    private final UserAccountService userAccountService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    /** Hesapları listeler; sayfadaki bütün roller tek ek sorguyla okunur. */
    public Page<UserView> search(UserListQuery query) {
        String roleName = RoleName.fromDatabase(query.filter()).map(RoleName::name).orElse("");
        Page<User> users = userRepository.search(SearchText.toPattern(query.q()), roleName, query.active(),
                query.toPageable(SORTS));
        Map<Long, List<UserRole>> rolesByUser = userRoleRepository
                .findWithRoleByUserIds(users.map(User::getUserId).getContent()).stream()
                .collect(Collectors.groupingBy(userRole -> userRole.getId().getUserId()));
        return users.map(user -> UserView.from(user, rolesByUser.getOrDefault(user.getUserId(), List.of())));
    }

    public UserDetailView getDetail(Long id) {
        User user = find(id);
        Optional<Doctor> doctor = doctorRepository.findByUser_UserId(id);
        Optional<Patient> patient = patientRepository.findByUser_UserId(id);
        return new UserDetailView(UserView.from(user, user.getUserRoles()),
                doctor.map(Doctor::getDoctorId).orElse(null),
                doctor.map(d -> d.getFirstName() + " " + d.getLastName()).orElse(null),
                patient.map(Patient::getPatientId).orElse(null),
                patient.map(p -> p.getFirstName() + " " + p.getLastName()).orElse(null));
    }

    public UserForm getForm(Long id) {
        User user = find(id);
        UserForm form = new UserForm();
        form.setEmail(user.getEmail());
        form.setRole(primaryRole(user));
        return form;
    }

    public List<RoleView> getRoles() {
        return Arrays.stream(RoleName.values())
                .map(role -> new RoleView(role, describePermissions(role),
                        userRoleRepository.countByRole_RoleName(role.name())))
                .toList();
    }

    /** Hesabı açar; hasta rolünde hasta kaydına bağlar. Biri başarısız olursa ikisi de geri alınır. */
    @Transactional
    public Long create(UserCreateForm form) {
        requireAssignable(form.getRole());
        Patient patient = form.getRole() == RoleName.PATIENT ? findUnlinkedPatient(form.getNationalId()) : null;
        User user = userAccountService.createAccount(form.getUsername(), form.getEmail(), form.getPassword(),
                form.getRole());
        if (patient != null) {
            link(patient, user);
        }
        userRepository.flush();
        return user.getUserId();
    }

    /** E-posta ve rolü günceller; hasta rolüne geçen hesabı hasta kaydına bağlar. */
    @Transactional
    public void update(Long id, UserForm form, Long actorId) {
        Role adminRole = lockAdminRole();
        User user = find(id);
        String email = form.getEmail().strip();
        if (userRepository.existsByEmailIgnoreCaseAndUserIdNot(email, id)) {
            throw new DuplicateAccountException(DuplicateAccountException.EMAIL);
        }
        boolean roleChanged = form.getRole() != primaryRole(user);
        if (roleChanged) {
            requireRoleChangeAllowed(user, form.getRole(), actorId);
        }
        if (form.getRole() == RoleName.PATIENT
                && (roleChanged || StringUtils.hasText(form.getNationalId()))
                && patientRepository.findByUser_UserId(id).isEmpty()) {
            link(findUnlinkedPatient(form.getNationalId()), user);
        }
        user.setEmail(email);
        if (roleChanged) {
            replaceRoles(user, form.getRole() == RoleName.ADMIN ? adminRole : findRole(form.getRole()));
            events.publishEvent(new AccountAccessChangedEvent(id));
        }
        userRepository.flush();
    }

    @Transactional
    public void activate(Long id) {
        find(id).setActive(true);
    }

    @Transactional
    public void deactivate(Long id, Long actorId) {
        lockAdminRole();
        User user = find(id);
        if (id.equals(actorId)) {
            throw new AccountRuleException("Kendi hesabınızı pasifleştiremezsiniz.");
        }
        if (isLastActiveAdmin(user)) {
            throw new AccountRuleException("Son etkin yönetici hesabı pasifleştirilemez.");
        }
        user.setActive(false);
        events.publishEvent(new AccountAccessChangedEvent(id));
    }

    @Transactional
    public void changePassword(Long id, String rawPassword) {
        find(id).setPasswordHash(passwordEncoder.encode(rawPassword));
        events.publishEvent(new AccountAccessChangedEvent(id));
    }

    /** Hesabı siler. Bağlı hasta kaydı korunur, yalnızca hesap bağlantısı boşalır (SET NULL). */
    @Transactional
    public void delete(Long id, Long actorId) {
        lockAdminRole();
        User user = find(id);
        if (id.equals(actorId)) {
            throw new AccountRuleException("Kendi hesabınızı silemezsiniz.");
        }
        if (isLastActiveAdmin(user)) {
            throw new AccountRuleException("Son etkin yönetici hesabı silinemez.");
        }
        if (doctorRepository.findByUser_UserId(id).isPresent()) {
            throw doctorAccount();
        }
        try {
            patientRepository.findByUser_UserId(id).ifPresent(patient -> patient.setUser(null));
            userRoleRepository.deleteAll(user.getUserRoles());
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bu hesaba doktor kaydı eklemiş olabilir.
            throw doctorAccount();
        }
        events.publishEvent(new AccountAccessChangedEvent(id));
    }

    private void requireRoleChangeAllowed(User user, RoleName newRole, Long actorId) {
        Long id = user.getUserId();
        if (hasRole(user, RoleName.DOCTOR) && doctorRepository.findByUser_UserId(id).isPresent()) {
            throw roleConflict("Doktor kaydı olan hesabın rolü değiştirilemez.");
        }
        if (hasRole(user, RoleName.PATIENT) && patientRepository.findByUser_UserId(id).isPresent()) {
            throw roleConflict("Bir hastaya bağlı hesabın rolü değiştirilemez.");
        }
        if (id.equals(actorId) && hasRole(user, RoleName.ADMIN) && newRole != RoleName.ADMIN) {
            throw roleConflict("Kendi yönetici rolünüzü bırakamazsınız.");
        }
        if (newRole != RoleName.ADMIN && isLastActiveAdmin(user)) {
            throw roleConflict("Son etkin yöneticinin rolü değiştirilemez.");
        }
        requireAssignable(newRole);
    }

    private void requireAssignable(RoleName role) {
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw roleConflict("Doktor hesabı, doktor kaydıyla birlikte Doktorlar ekranından açılır.");
        }
    }

    private Patient findUnlinkedPatient(String nationalId) {
        if (!StringUtils.hasText(nationalId)) {
            throw new FieldConflictException("nationalId", "Hasta hesabı için T.C. kimlik no zorunludur.");
        }
        Patient patient = patientRepository.findAndLockByNationalId(nationalId)
                .orElseThrow(() -> new FieldConflictException("nationalId",
                        "Bu kimlik numarasıyla kayıtlı hasta yok. Önce hasta kaydını ekleyin."));
        if (patient.getUser() != null) {
            throw new FieldConflictException("nationalId", "Bu hasta başka bir hesaba bağlı.");
        }
        return patient;
    }

    /** Hesabı hastaya bağlar; hastaya önceden verilmiş etkinleştirme kodu artık kullanılamaz. */
    private void link(Patient patient, User user) {
        patient.setUser(user);
        activationCodeRepository.deleteByPatient(patient.getPatientId());
    }

    private void replaceRoles(User user, Role role) {
        userRoleRepository.deleteAll(user.getUserRoles());
        user.getUserRoles().clear();
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        user.getUserRoles().add(userRoleRepository.save(userRole));
    }

    /** Eş zamanlı iki işlemin son yöneticiyi birlikte kaldırmasını önler. */
    private Role lockAdminRole() {
        return roleRepository.findAndLockByRoleName(RoleName.ADMIN.name())
                .orElseThrow(() -> missingRole(RoleName.ADMIN));
    }

    private boolean isLastActiveAdmin(User user) {
        return user.isActive() && hasRole(user, RoleName.ADMIN)
                && userRepository.countOtherActiveUsers(RoleName.ADMIN.name(), user.getUserId()) == 0;
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }

    private Role findRole(RoleName roleName) {
        return roleRepository.findByRoleName(roleName.name()).orElseThrow(() -> missingRole(roleName));
    }

    private static RoleName primaryRole(User user) {
        return Arrays.stream(RoleName.values()).filter(role -> hasRole(user, role)).findFirst().orElse(null);
    }

    private static boolean hasRole(User user, RoleName roleName) {
        return user.getUserRoles().stream()
                .anyMatch(userRole -> roleName.name().equals(userRole.getRole().getRoleName()));
    }

    /** Açıklamalar SecurityConfig kurallarını anlatır; kural değişirse burası da güncellenmelidir. */
    private static String describePermissions(RoleName role) {
        return switch (role) {
            case ADMIN -> "Kullanıcıları, çalışma saatlerini ve ilaç, tanı, tetkik tanımlarını yönetir. "
                    + "Hasta, doktor, bölüm ve randevu kayıtlarını ekler, günceller ve siler. "
                    + "Hesabı olmayan hastaya etkinleştirme kodu verir. "
                    + "Şikâyet başvurularını randevuya yönlendirir veya not yazarak kapatır.";
            case DOCTOR -> "Kendi randevularını ve hastalarını görür. Muayene kaydı açar ve günceller, "
                    + "tanı ve tetkik sonucu ekler, reçete yazar.";
            case RECEPTIONIST -> "Hasta kayıtlarını ekler ve günceller, hesabı olmayan hastaya etkinleştirme kodu "
                    + "verir. Randevu oluşturur, günceller ve iptal eder. "
                    + "Şikâyet başvurularını randevuya yönlendirir veya not yazarak kapatır. "
                    + "Hasta ve randevu kaydı silemez, doktor ve bölümleri yalnızca görüntüler.";
            case PATIENT -> "Kendi randevularını, muayenelerini, tetkik sonuçlarını ve reçetelerini görür. "
                    + "Randevu alır ve iptal eder, ilaç kullanımını kaydeder. Şikâyetini yazar; basit durumda "
                    + "bölüm ve doktor önerisi alır, diğer durumlarda başvurusu danışmaya iletilir. "
                    + "Hesabını kayıt sayfasından veya danışmadan aldığı etkinleştirme koduyla kendisi açabilir.";
        };
    }

    private static FieldConflictException roleConflict(String message) {
        return new FieldConflictException("role", message);
    }

    private static AccountRuleException doctorAccount() {
        return new AccountRuleException("Doktor kaydı olan hesap silinemez. Girişi kapatmak için hesabı "
                + "pasifleştirin.");
    }

    private static IllegalStateException missingRole(RoleName roleName) {
        return new IllegalStateException("roller tablosunda rol yok: " + roleName);
    }
}
