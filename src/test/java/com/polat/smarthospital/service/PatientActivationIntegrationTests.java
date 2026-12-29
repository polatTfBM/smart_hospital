package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.enums.PatientAccountStatus;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.security.AuthenticatedUser;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

/**
 * Personelin eklediği hastanın kodla hesap açmasını gerçek PostgreSQL üzerinde dener.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PatientActivationIntegrationTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";
    private static final String NATIONAL_ID = "99999999951";
    private static final String UNKNOWN_NATIONAL_ID = "99999999952";
    private static final String WRONG_CODE = "ZZZZZ-ZZZZZ";
    private static final String REJECTED =
            "Kimlik numarası veya etkinleştirme kodu geçersiz. Yeni kod için danışmaya başvurun.";

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private PatientActivationService activationService;
    @Autowired
    private PatientService patientService;
    @Autowired
    private UserAccountService userAccountService;
    @Autowired
    private UserManagementService userManagementService;

    private Long patientId;
    private Long staffId;

    enum Rejection { UNKNOWN_PATIENT, NO_CODE, WRONG, MALFORMED, EXPIRED, USED, BLOCKED, HAS_ACCOUNT }

    @BeforeEach
    void createPatientByStaff() {
        staffId = userAccountService.createAccount("staff" + tag, "staff" + email(), PASSWORD,
                RoleName.RECEPTIONIST).getUserId();
        PatientForm form = new PatientForm();
        form.setFirstName("Deneme");
        form.setLastName("Hasta");
        form.setNationalId(NATIONAL_ID);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        form.setEmail("hasta" + email());
        form.setAddress("Deneme adresi");
        patientId = patientService.create(form);
        refresh();
    }

    @Test
    void patientAddedByStaffOpensAccountAndSeesOwnPages() throws Exception {
        String code = createCodeOnScreen(RoleName.RECEPTIONIST);
        Map<String, Object> before = patientRow();

        assertThat(activate(NATIONAL_ID, code, tag, email())).isEqualTo("/login?activated");
        refresh();

        Map<String, Object> after = patientRow();
        assertThat(after.remove("user_id")).isNotNull();
        before.remove("user_id");
        assertThat(after).isEqualTo(before);
        assertThat(codeRow().get("used_at")).isNotNull();

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf()).param("username", tag)
                .param("password", PASSWORD)).andExpect(redirectedUrl("/"));
        for (String path : List.of("/patient", "/patient/appointments", "/patient/records")) {
            mockMvc.perform(get(path).session(session)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/patients").session(session)).andExpect(status().isForbidden());
    }

    /** Personel hastayı eklediğinde kod kendiliğinden oluşur ve hasta o kodla hesabını açar. */
    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "RECEPTIONIST"})
    void addingPatientCreatesUsableCode(RoleName role) throws Exception {
        MvcResult result = addPatient(role, UNKNOWN_NATIONAL_ID).andExpect(status().isFound()).andReturn();
        refresh();
        String address = result.getResponse().getRedirectedUrl();
        String code = (String) result.getFlashMap().get("activationCode");
        assertThat(address).matches("/patients/[0-9]+");

        String page = mockMvc.perform(get(address).with(actor(role)).flashAttrs(result.getFlashMap()))
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains(code, "Hasta eklendi.", "/activate", UNKNOWN_NATIONAL_ID);
        assertThat(mockMvc.perform(get(address).with(actor(role))).andReturn().getResponse().getContentAsString())
                .contains("Etkin kod var", "Yeni kod oluşturulursa eski kod geçersiz olur.")
                .doesNotContain(code, "Hasta eklendi.");
        assertThat(activate(UNKNOWN_NATIONAL_ID, code, tag, email())).isEqualTo("/login?activated");
    }

    @Test
    void rejectedPatientFormCreatesNoCode() throws Exception {
        Long before = countCodes();
        addPatient(RoleName.RECEPTIONIST, "123").andExpect(status().isOk());
        // Kimlik numarası kayıtlı olan hasta ikinci kez eklenmez, var olan hastaya da kod üretilmez.
        addPatient(RoleName.RECEPTIONIST, NATIONAL_ID).andExpect(status().isOk());
        assertThat(countCodes()).isEqualTo(before);
    }

    @Test
    void ownRegistrationCreatesNoCode() throws Exception {
        Long before = countCodes();
        mockMvc.perform(post("/register").with(csrf()).params(patientParams(UNKNOWN_NATIONAL_ID))
                        .param("email", email()).param("username", tag).param("password", PASSWORD)
                        .param("passwordRepeat", PASSWORD))
                .andExpect(redirectedUrl("/login?registered"));
        assertThat(countCodes()).isEqualTo(before);
    }

    @Test
    void codeIsShownOnlyOnceAndStoredOnlyAsHash() throws Exception {
        String code = createCodeOnScreen(RoleName.ADMIN);

        assertThat(detailPage()).contains("Etkin kod var").doesNotContain(code);
        Map<String, Object> row = codeRow();
        assertThat(row.values().stream().map(String::valueOf))
                .noneMatch(value -> value.contains(code) || value.contains(code.replace("-", "")));
        assertThat(passwordEncoder.matches(code.replace("-", ""), (String) row.get("code_hash"))).isTrue();
        assertThat(row).containsEntry("created_by", staffId).containsEntry("failed_attempts", 0);
        assertThat(jdbcTemplate.queryForObject("""
                select expires_at - created_at = interval '72 hours' from hasta_etkinlestirme_kodlari
                where patient_id = ?""", Boolean.class, patientId)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(Rejection.class)
    void everyRejectionGivesTheSameAnswer(Rejection rejection) throws Exception {
        String code = rejection == Rejection.NO_CODE ? "ABCDE-FGH23" : activationService.createCode(patientId, staffId);
        refresh();
        switch (rejection) {
            case WRONG -> code = WRONG_CODE;
            case MALFORMED -> code = "yanlış kod 0 1 !";
            case EXPIRED -> updateCode("expires_at = created_at - interval '1 minute'");
            case USED -> updateCode("used_at = created_at");
            case BLOCKED -> updateCode("failed_attempts = 5");
            case HAS_ACCOUNT -> jdbcTemplate.update("update hastalar set user_id = ? where patient_id = ?",
                    staffId, patientId);
            default -> { }
        }
        String nationalId = rejection == Rejection.UNKNOWN_PATIENT ? UNKNOWN_NATIONAL_ID : NATIONAL_ID;

        String page = activate(nationalId, code, tag, email());

        assertThat(page).contains(REJECTED).doesNotContain(PASSWORD, "Deneme Hasta", "is-invalid");
        assertThat(page.split("notice-error", -1)).hasSize(2);
        assertThat(countUsers(tag)).isZero();
    }

    @Test
    void correctCodeIsRejectedAfterFiveWrongAttempts() throws Exception {
        String code = activationService.createCode(patientId, staffId);
        for (int attempt = 1; attempt <= 6; attempt++) {
            assertThat(activate(NATIONAL_ID, WRONG_CODE, tag, email())).contains(REJECTED);
            refresh();
            assertThat(codeRow()).containsEntry("failed_attempts", Math.min(attempt, 5));
        }

        assertThat(activate(NATIONAL_ID, code, tag, email())).contains(REJECTED);
        assertThat(activationService.getAccount(patientId).status()).isEqualTo(PatientAccountStatus.CODE_BLOCKED);
        assertThat(detailPage()).contains("5 kez yanlış girildiği için kapandı");

        String newCode = activationService.createCode(patientId, staffId);
        assertThat(activate(NATIONAL_ID, newCode, tag, email())).isEqualTo("/login?activated");
    }

    @Test
    void usedCodeCannotOpenSecondAccount() throws Exception {
        String code = activationService.createCode(patientId, staffId);
        assertThat(activate(NATIONAL_ID, code, tag, email())).isEqualTo("/login?activated");
        refresh();
        assertThat(activate(NATIONAL_ID, code, tag + "2", "iki" + email())).contains(REJECTED);

        // Hesap sonradan silinse bile kullanılmış kod yeniden çalışmaz.
        jdbcTemplate.update("update hastalar set user_id = null where patient_id = ?", patientId);
        refresh();
        assertThat(activate(NATIONAL_ID, code, tag + "2", "iki" + email())).contains(REJECTED);
        assertThat(countUsers(tag + "2")).isZero();
    }

    @Test
    void newCodeReplacesTheOldOne() throws Exception {
        String oldCode = activationService.createCode(patientId, staffId);
        String newCode = activationService.createCode(patientId, staffId);

        assertThat(activate(NATIONAL_ID, oldCode, tag, email())).contains(REJECTED);
        assertThat(jdbcTemplate.queryForObject("select count(*) from hasta_etkinlestirme_kodlari where patient_id = ?",
                Long.class, patientId)).isEqualTo(1);
        String typed = " " + newCode.replace("-", " ").toLowerCase(Locale.ROOT);
        assertThat(activate(NATIONAL_ID, typed, tag, email())).isEqualTo("/login?activated");
    }

    @Test
    void expiredCodeIsExplainedToStaff() throws Exception {
        activationService.createCode(patientId, staffId);
        refresh();
        updateCode("expires_at = created_at - interval '1 minute'");

        assertThat(detailPage()).contains("Kodun süresi doldu", "Etkinleştirme kodu oluştur");
    }

    @Test
    void takenUsernameOrEmailDoesNotConsumeTheCode() throws Exception {
        String code = activationService.createCode(patientId, staffId);
        refresh();

        assertThat(activate(NATIONAL_ID, code, "STAFF" + tag, email())).contains("Bu kullanıcı adı alınmış.")
                .doesNotContain(REJECTED);
        assertThat(activate(NATIONAL_ID, code, tag, "STAFF" + email()))
                .contains("Bu e-posta adresi başka bir hesapta kullanılıyor.").doesNotContain(REJECTED);
        refresh();
        assertThat(codeRow()).containsEntry("failed_attempts", 0).containsEntry("used_at", null);
        // Yanlış kodda hesap bilgisinin alınmış olduğu açıklanmaz.
        assertThat(activate(NATIONAL_ID, WRONG_CODE, "staff" + tag, email())).contains(REJECTED)
                .doesNotContain("alınmış");
    }

    @Test
    void roleAndIdentifiersInRequestAreIgnored() throws Exception {
        String code = activationService.createCode(patientId, staffId);
        mockMvc.perform(post("/activate").with(csrf()).param("nationalId", NATIONAL_ID).param("code", code)
                        .param("username", tag).param("email", email()).param("password", PASSWORD)
                        .param("passwordRepeat", PASSWORD).param("role", "ADMIN").param("roles", "ADMIN")
                        .param("userId", staffId.toString()).param("patientId", "1"))
                .andExpect(redirectedUrl("/login?activated"));
        refresh();

        assertThat(jdbcTemplate.queryForList("""
                select r.role_name from kullanicilar u join kullanici_rolleri ur using (user_id) join roller r using (role_id)
                where u.username = ?""", String.class, tag)).containsExactly("PATIENT");
        assertThat(jdbcTemplate.queryForObject("""
                select p.patient_id from hastalar p join kullanicilar u using (user_id) where u.username = ?""",
                Long.class, tag)).isEqualTo(patientId);
    }

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void onlyAdminAndReceptionistCreateCodes(RoleName role) throws Exception {
        boolean allowed = role == RoleName.ADMIN || role == RoleName.RECEPTIONIST;
        mockMvc.perform(post("/patients/" + patientId + "/activation-code").with(actor(role)).with(csrf()))
                .andExpect(status().is(allowed ? 302 : 403));
        assertThat(jdbcTemplate.queryForObject("select count(*) from hasta_etkinlestirme_kodlari where patient_id = ?",
                Long.class, patientId)).isEqualTo(allowed ? 1 : 0);
    }

    @Test
    void patientWithAccountGetsNoCode() throws Exception {
        linkByAdmin(false);

        assertThat(detailPage()).contains("Hastanın giriş hesabı var.").doesNotContain("/activation-code");
        assertThatThrownBy(() -> activationService.createCode(patientId, staffId))
                .isInstanceOf(FieldConflictException.class);
        mockMvc.perform(post("/patients/" + patientId + "/activation-code").with(actor(RoleName.ADMIN)).with(csrf()))
                .andExpect(redirectedUrl("/patients/" + patientId ))
                .andExpect(flash().attributeExists("errorMessage"))
                .andExpect(flash().attributeCount(1));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void linkingByAdminInvalidatesTheCode(boolean byRoleChange) throws Exception {
        String code = activationService.createCode(patientId, staffId);
        linkByAdmin(byRoleChange);
        assertThat(patientRow().get("user_id")).isNotNull();

        // Bağlantı sonradan kalksa bile eski kod çalışmaz.
        jdbcTemplate.update("update hastalar set user_id = null where patient_id = ?", patientId);
        refresh();
        assertThat(activate(NATIONAL_ID, code, tag, email())).contains(REJECTED);
    }

    @Test
    void deletingPatientOrStaffAccountKeepsTheDatabaseConsistent() {
        activationService.createCode(patientId, staffId);
        refresh();
        userManagementService.delete(staffId, -1L);
        refresh();
        assertThat(codeRow().get("created_by")).isNull();
        patientService.delete(patientId);
        refresh();
        assertThat(jdbcTemplate.queryForObject("select count(*) from hasta_etkinlestirme_kodlari where patient_id = ?",
                Long.class, patientId)).isZero();
    }

    @Test
    void unknownPatientIsNotFound() throws Exception {
        mockMvc.perform(post("/patients/999999999/activation-code").with(actor(RoleName.ADMIN)).with(csrf()))
                .andExpect(status().isNotFound());
    }

    /** Hastayı yönetici ekranının servisiyle bir hesaba bağlar. */
    private void linkByAdmin(boolean byRoleChange) {
        if (byRoleChange) {
            Long id = userAccountService.createAccount("link" + tag, "link" + email(), PASSWORD,
                    RoleName.RECEPTIONIST).getUserId();
            UserForm form = new UserForm();
            form.setEmail("link" + email());
            form.setRole(RoleName.PATIENT);
            form.setNationalId(NATIONAL_ID);
            userManagementService.update(id, form, staffId);
        } else {
            UserCreateForm form = new UserCreateForm();
            form.setUsername("link" + tag);
            form.setEmail("link" + email());
            form.setPassword(PASSWORD);
            form.setRole(RoleName.PATIENT);
            form.setNationalId(NATIONAL_ID);
            userManagementService.create(form);
        }
        refresh();
    }

    /** Kodu personel ekranından üretir ve yönlendirmeden sonra açılan sayfadan okur. */
    private String createCodeOnScreen(RoleName role) throws Exception {
        MvcResult result = mockMvc.perform(post("/patients/" + patientId + "/activation-code")
                .with(actor(role)).with(csrf())).andExpect(redirectedUrl("/patients/" + patientId )).andReturn();
        refresh();
        String code = (String) result.getFlashMap().get("activationCode");
        String page = mockMvc.perform(get("/patients/" + patientId).with(actor(role))
                .flashAttrs(result.getFlashMap())).andReturn().getResponse().getContentAsString();
        assertThat(page).contains(code, "bir daha gösterilmez");
        return code;
    }

    private ResultActions addPatient(RoleName role, String nationalId) throws Exception {
        return mockMvc.perform(post("/patients").with(actor(role)).with(csrf()).params(patientParams(nationalId)));
    }

    private static MultiValueMap<String, String> patientParams(String nationalId) {
        return MultiValueMap.fromSingleValue(Map.of("firstName", "Yeni", "lastName", "Hasta",
                "nationalId", nationalId, "birthDate", "1990-01-01", "gender", "Diğer", "phone", "0500 000 00 00"));
    }

    private Long countCodes() {
        entityManager.flush();
        return jdbcTemplate.queryForObject("select count(*) from hasta_etkinlestirme_kodlari", Long.class);
    }

    private String detailPage() throws Exception {
        return mockMvc.perform(get("/patients/" + patientId).with(actor(RoleName.RECEPTIONIST)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    /** Başarılı etkinleştirmede yönlendirme adresini, rette sayfayı döndürür. */
    private String activate(String nationalId, String code, String username, String email) throws Exception {
        var response = mockMvc.perform(post("/activate").with(csrf()).param("nationalId", nationalId)
                .param("code", code).param("username", username).param("email", email)
                .param("password", PASSWORD).param("passwordRepeat", PASSWORD)).andReturn().getResponse();
        return response.getRedirectedUrl() != null ? response.getRedirectedUrl() : response.getContentAsString();
    }

    private RequestPostProcessor actor(RoleName role) {
        return user(new AuthenticatedUser(staffId, "staff" + tag, "ozet", true, List.of(role)));
    }

    private void updateCode(String assignment) {
        jdbcTemplate.update("update hasta_etkinlestirme_kodlari set " + assignment + " where patient_id = ?", patientId);
        entityManager.clear();
    }

    private Map<String, Object> codeRow() {
        return jdbcTemplate.queryForMap("select * from hasta_etkinlestirme_kodlari where patient_id = ?", patientId);
    }

    private Map<String, Object> patientRow() {
        return jdbcTemplate.queryForMap("select * from hastalar where patient_id = ?", patientId);
    }

    private Long countUsers(String username) {
        return jdbcTemplate.queryForObject("select count(*) from kullanicilar where username = ?", Long.class, username);
    }

    private String email() {
        return tag + "@example.com";
    }

    private void refresh() {
        entityManager.flush();
        entityManager.clear();
    }
}
