package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.PatientRegistrationForm;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.security.AuthenticatedUser;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

/**
 * Hastanın kendi hesabını açmasını gerçek PostgreSQL üzerinde dener.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PatientRegistrationIntegrationTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";
    private static final String NATIONAL_ID = "99999999961";
    private static final String OTHER_NATIONAL_ID = "99999999962";
    private static final String REJECTED = "Bu bilgilerle çevrimiçi kayıt yapılamadı.";

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PatientRegistrationService registrationService;
    @Autowired
    private PatientService patientService;
    @Autowired
    private UserManagementService userManagementService;

    @Test
    void registeredPatientSignsInAndOpensOwnPages() throws Exception {
        assertThat(register(tag, email(), NATIONAL_ID)).isEqualTo("/login?registered");
        refresh();

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).with(csrf()).param("username", tag)
                .param("password", PASSWORD)).andExpect(redirectedUrl("/"));
        mockMvc.perform(get("/").session(session)).andExpect(redirectedUrl("/patient"));
        for (String path : List.of("/patient", "/patient/appointments", "/patient/records")) {
            mockMvc.perform(get(path).session(session)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/admin/users").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void roleAndIdentifiersInRequestAreIgnored() throws Exception {
        Long otherPatientId = createPatient(OTHER_NATIONAL_ID, null);
        mockMvc.perform(post("/register").with(csrf()).params(params(tag, email(), NATIONAL_ID))
                        .param("role", "ADMIN").param("roles", "ADMIN").param("userRoles[0].role.roleId", "1")
                        .param("userId", "1").param("patientId", otherPatientId.toString())
                        .param("active", "false"))
                .andExpect(redirectedUrl("/login?registered"));
        refresh();

        assertThat(jdbcTemplate.queryForList("""
                select r.role_name from kullanicilar u join kullanici_rolleri ur using (user_id) join roller r using (role_id)
                where u.username = ?""", String.class, tag)).containsExactly("PATIENT");
        assertThat(jdbcTemplate.queryForObject("""
                select p.national_id from hastalar p join kullanicilar u using (user_id) where u.username = ?""",
                String.class, tag)).isEqualTo(NATIONAL_ID);
        assertThat(patientRow(OTHER_NATIONAL_ID).get("user_id")).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void existingPatientIsNeitherLinkedNorChanged(boolean hasAccount) throws Exception {
        createPatient(NATIONAL_ID, "eski" + email());
        if (hasAccount) {
            createAccount("eski" + tag, "hesap" + email());
        }
        refresh();
        Map<String, Object> before = patientRow(NATIONAL_ID);

        String page = register(tag, email(), NATIONAL_ID);

        assertThat(page).contains(REJECTED).doesNotContain("eski" + tag, "Mevcut", PASSWORD);
        refresh();
        assertThat(patientRow(NATIONAL_ID)).isEqualTo(before);
        assertThat(countUsers(tag)).isZero();
    }

    @Test
    void emailOfPatientOrAccountGivesTheSameAnswer() throws Exception {
        createPatient(NATIONAL_ID, "hasta" + email());
        createAccount("eski" + tag, "hesap" + email());

        assertThat(register(tag, "hasta" + email(), OTHER_NATIONAL_ID)).contains(REJECTED);
        assertThat(register(tag, "HESAP" + email(), OTHER_NATIONAL_ID)).contains(REJECTED);
        assertThat(countUsers(tag)).isZero();
    }

    @Test
    void takenUsernameIsShownOnItsField() throws Exception {
        createPatient(NATIONAL_ID, null);
        createAccount(tag, "hesap" + email());

        assertThat(register(tag.toUpperCase(Locale.ROOT), email(), OTHER_NATIONAL_ID))
                .contains("Bu kullanıcı adı alınmış.").doesNotContain(REJECTED);
    }

    /** Hesap yazıldıktan sonra hasta kaydı reddedilir; servis kendi işlemini geri aldığı için iz kalmaz. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failureHalfwayLeavesNeitherAccountNorPatient() {
        PatientRegistrationForm form = new PatientRegistrationForm();
        fill(form, NATIONAL_ID, email());
        form.setUsername(tag);
        form.setPassword(PASSWORD);
        form.setBirthDate(LocalDate.now().plusYears(1));

        assertThatThrownBy(() -> registrationService.register(form))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(countUsers(tag)).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from hastalar where email = ?", Long.class, email()))
                .isZero();
    }

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void staffAccountsAreOpenedOnlyByAdmin(RoleName role) throws Exception {
        AuthenticatedUser actor = new AuthenticatedUser(-1L, "deneme", "ozet", true, List.of(role));
        for (String staffRole : List.of("ADMIN", "RECEPTIONIST")) {
            String username = tag + staffRole.charAt(0);
            mockMvc.perform(post("/admin/users").with(user(actor)).with(csrf()).param("username", username)
                            .param("email", username + "@example.com").param("role", staffRole)
                            .param("password", PASSWORD).param("passwordRepeat", PASSWORD))
                    .andExpect(status().is(role == RoleName.ADMIN ? 302 : 403));
            assertThat(countUsers(username)).isEqualTo(role == RoleName.ADMIN ? 1 : 0);
        }
        mockMvc.perform(get("/doctors/new").with(user(actor)))
                .andExpect(status().is(role == RoleName.ADMIN ? 200 : 403));
    }

    @Test
    void registrationPageIsOpenToVisitors() throws Exception {
        mockMvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hasta kaydı")));
    }

    /** Başarılı kayıtta yönlendirme adresini, reddedilen kayıtta sayfayı döndürür. */
    private String register(String username, String email, String nationalId) throws Exception {
        var response = mockMvc.perform(post("/register").with(csrf()).params(params(username, email, nationalId)))
                .andReturn().getResponse();
        return response.getRedirectedUrl() != null ? response.getRedirectedUrl() : response.getContentAsString();
    }

    private static MultiValueMap<String, String> params(String username, String email, String nationalId) {
        return MultiValueMap.fromSingleValue(Map.ofEntries(
                Map.entry("firstName", "Deneme"), Map.entry("lastName", "Hasta"),
                Map.entry("nationalId", nationalId), Map.entry("birthDate", "1990-01-01"),
                Map.entry("gender", "Diğer"), Map.entry("phone", "0500 000 00 00"), Map.entry("email", email),
                Map.entry("username", username), Map.entry("password", PASSWORD),
                Map.entry("passwordRepeat", PASSWORD)));
    }

    private Long createPatient(String nationalId, String email) {
        PatientForm form = new PatientForm();
        fill(form, nationalId, email);
        form.setFirstName("Mevcut");
        return patientService.create(form);
    }

    private void createAccount(String username, String email) {
        UserCreateForm form = new UserCreateForm();
        form.setUsername(username);
        form.setEmail(email);
        form.setPassword(PASSWORD);
        form.setRole(RoleName.PATIENT);
        form.setNationalId(NATIONAL_ID);
        userManagementService.create(form);
    }

    private static void fill(PatientForm form, String nationalId, String email) {
        form.setFirstName("Deneme");
        form.setLastName("Hasta");
        form.setNationalId(nationalId);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        form.setEmail(email);
    }

    private Map<String, Object> patientRow(String nationalId) {
        return jdbcTemplate.queryForMap("select * from hastalar where national_id = ?", nationalId);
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
