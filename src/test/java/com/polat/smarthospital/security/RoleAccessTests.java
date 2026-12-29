package com.polat.smarthospital.security;

import static com.polat.smarthospital.enums.RoleName.ADMIN;
import static com.polat.smarthospital.enums.RoleName.DOCTOR;
import static com.polat.smarthospital.enums.RoleName.PATIENT;
import static com.polat.smarthospital.enums.RoleName.RECEPTIONIST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.polat.smarthospital.config.SecurityConfig;
import com.polat.smarthospital.controller.HomeController;
import com.polat.smarthospital.controller.LoginController;
import com.polat.smarthospital.dto.DashboardView;
import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.service.DashboardService;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rol yetkilerini veritabanı olmadan sınar.
 * Modül denetleyicileri yüklenmediği için izin verilen modül adresi 404, yasak olan 403 döner.
 */
@WebMvcTest(controllers = {LoginController.class, HomeController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, UnlistedPageAuthorizationManager.class,
        RoleAccessTests.UnlistedController.class})
class RoleAccessTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private DashboardService dashboardService;

    @BeforeEach
    void giveEmptyDashboards() {
        DashboardView empty = new DashboardView(List.of(), List.of(), List.of(), List.of());
        when(dashboardService.getForAdmin()).thenReturn(empty);
        when(dashboardService.getForReceptionist()).thenReturn(empty);
        when(dashboardService.getForDoctor(1L)).thenReturn(empty);
        when(dashboardService.getForPatient(1L)).thenReturn(empty);
    }

    static Stream<Arguments> accessRules() {
        Set<RoleName> admin = Set.of(ADMIN);
        Set<RoleName> staff = Set.of(ADMIN, RECEPTIONIST);
        Set<RoleName> doctor = Set.of(DOCTOR);
        Set<RoleName> patient = Set.of(PATIENT);
        return Stream.of(
                Arguments.of("GET", "/admin/kayit", admin),
                Arguments.of("GET", "/doctor/kayit", Set.of(DOCTOR)),
                Arguments.of("GET", "/receptionist/kayit", Set.of(RECEPTIONIST)),
                Arguments.of("GET", "/patient/kayit", Set.of(PATIENT)),
                Arguments.of("GET", "/patients", staff),
                Arguments.of("GET", "/patients/5/edit", staff),
                Arguments.of("POST", "/patients", staff),
                Arguments.of("POST", "/patients/5", staff),
                Arguments.of("POST", "/patients/5/delete", admin),
                Arguments.of("POST", "/patients/5/activation-code", staff),
                Arguments.of("GET", "/doctors", staff),
                Arguments.of("GET", "/doctors/5", staff),
                Arguments.of("GET", "/doctors/new", admin),
                Arguments.of("GET", "/doctors/5/edit", admin),
                Arguments.of("POST", "/doctors", admin),
                Arguments.of("POST", "/doctors/5", admin),
                Arguments.of("POST", "/doctors/5/delete", admin),
                Arguments.of("GET", "/departments", staff),
                Arguments.of("GET", "/departments/new", admin),
                Arguments.of("GET", "/departments/5/edit", admin),
                Arguments.of("POST", "/departments", admin),
                Arguments.of("POST", "/departments/5/delete", admin),
                Arguments.of("POST", "/appointments", staff),
                Arguments.of("POST", "/appointments/5/delete", admin),
                Arguments.of("GET", "/appointments", staff),
                Arguments.of("GET", "/appointments/calendar", staff),
                Arguments.of("GET", "/appointments/new", staff),
                Arguments.of("GET", "/appointments/5", staff),
                Arguments.of("GET", "/appointments/5/edit", staff),
                Arguments.of("POST", "/appointments/5", staff),
                Arguments.of("POST", "/appointments/5/cancel", staff),
                Arguments.of("GET", "/appointments/requests", staff),
                Arguments.of("GET", "/appointments/requests/5", staff),
                Arguments.of("POST", "/appointments/requests/5/close", staff),
                Arguments.of("GET", "/admin/schedules", admin),
                Arguments.of("POST", "/admin/schedules", admin),
                Arguments.of("POST", "/admin/schedules/5/delete", admin),
                Arguments.of("GET", "/admin/medications", admin),
                Arguments.of("POST", "/admin/medications", admin),
                Arguments.of("POST", "/admin/medications/5/delete", admin),
                Arguments.of("GET", "/admin/diagnoses", admin),
                Arguments.of("POST", "/admin/diagnoses", admin),
                Arguments.of("POST", "/admin/diagnoses/5/delete", admin),
                Arguments.of("GET", "/admin/examinations", admin),
                Arguments.of("POST", "/admin/examinations", admin),
                Arguments.of("POST", "/admin/examinations/5/delete", admin),
                Arguments.of("GET", "/admin/users", admin),
                Arguments.of("POST", "/admin/users", admin),
                Arguments.of("POST", "/admin/users/5/delete", admin),
                Arguments.of("GET", "/admin/roles", admin),
                Arguments.of("GET", "/doctor/appointments", doctor),
                Arguments.of("GET", "/doctor/appointments/calendar", doctor),
                Arguments.of("GET", "/doctor/appointments/5", doctor),
                Arguments.of("GET", "/doctor/appointments/5/record", doctor),
                Arguments.of("GET", "/doctor/patients", doctor),
                Arguments.of("GET", "/doctor/patients/5", doctor),
                Arguments.of("GET", "/doctor/records", doctor),
                Arguments.of("GET", "/doctor/records/5", doctor),
                Arguments.of("GET", "/doctor/records/5/edit", doctor),
                Arguments.of("GET", "/doctor/records/5/prescriptions/new", doctor),
                Arguments.of("GET", "/doctor/prescriptions", doctor),
                Arguments.of("GET", "/doctor/prescriptions/5", doctor),
                Arguments.of("POST", "/doctor/appointments/5/record", doctor),
                Arguments.of("POST", "/doctor/records/5", doctor),
                Arguments.of("POST", "/doctor/records/5/diagnoses", doctor),
                Arguments.of("POST", "/doctor/records/5/results", doctor),
                Arguments.of("POST", "/doctor/records/5/prescriptions", doctor),
                Arguments.of("GET", "/patient/triage", patient),
                Arguments.of("POST", "/patient/triage", patient),
                Arguments.of("POST", "/patient/triage/forward", patient),
                Arguments.of("POST", "/patient/triage/withdraw", patient),
                Arguments.of("GET", "/patient/appointments", patient),
                Arguments.of("GET", "/patient/appointments/new", patient),
                Arguments.of("GET", "/patient/appointments/5", patient),
                Arguments.of("GET", "/patient/records", patient),
                Arguments.of("GET", "/patient/records/5", patient),
                Arguments.of("GET", "/patient/results", patient),
                Arguments.of("GET", "/patient/prescriptions", patient),
                Arguments.of("GET", "/patient/prescriptions/5", patient),
                Arguments.of("POST", "/patient/appointments", patient),
                Arguments.of("POST", "/patient/appointments/5/cancel", patient),
                Arguments.of("POST", "/patient/prescriptions/5/logs", patient));
    }

    @ParameterizedTest(name = "{0} {1} yalnızca {2}")
    @MethodSource("accessRules")
    void onlyAllowedRolesPass(String method, String path, Set<RoleName> allowedRoles) throws Exception {
        for (RoleName role : RoleName.values()) {
            int actual = mockMvc.perform(request(HttpMethod.valueOf(method), path)
                            .with(user(principal(role))).with(csrf()))
                    .andReturn().getResponse().getStatus();
            assertThat(actual).as("%s %s, rol %s", method, path, role)
                    .isEqualTo(allowedRoles.contains(role) ? 404 : 403);
        }
    }

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void eachRoleOpensOnlyItsOwnHome(RoleName role) throws Exception {
        mockMvc.perform(get("/").with(user(principal(role)))).andExpect(redirectedUrl(role.getHomePath()));
        for (RoleName other : RoleName.values()) {
            mockMvc.perform(get(other.getHomePath()).with(user(principal(role))))
                    .andExpect(status().is(other == role ? 200 : 403));
        }
    }

    @ParameterizedTest
    @CsvSource({"/", "/admin", "/patients", "/doctors", "/olmayan-sayfa", "/unlisted"})
    void anonymousUserIsSentToLogin(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isFound()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void pageWithoutRuleIsClosedEvenToAdmin() throws Exception {
        mockMvc.perform(get("/unlisted").with(user(principal(ADMIN)))).andExpect(status().isForbidden());
        mockMvc.perform(get("/olmayan-sayfa").with(user(principal(ADMIN)))).andExpect(status().isNotFound());
    }

    @Test
    void unexpectedErrorShowsTurkishPageWithoutDetails() throws Exception {
        mockMvc.perform(get("/admin/failing").with(user(principal(ADMIN))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(Matchers.containsString("Bir sorun oluştu")))
                .andExpect(content().string(Matchers.not(
                        Matchers.containsString("gizli ayrinti"))));
    }

    @Test
    void loginPageIsPublicAndTurkish() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Giriş yap")));
    }

    @Test
    void validCredentialsOpenSession() throws Exception {
        givenAccount("yonetici", true);
        login("yonetici", PASSWORD).andExpect(redirectedUrl("/"));
    }

    @Test
    void wrongPasswordUnknownUserAndInactiveAccountGetSameAnswer() throws Exception {
        givenAccount("yonetici", true);
        givenAccount("pasif", false);
        login("yonetici", "yanlis").andExpect(redirectedUrl("/login?error"));
        login("olmayan", PASSWORD).andExpect(redirectedUrl("/login?error"));
        login("pasif", PASSWORD).andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/patients").with(user(principal(ADMIN)))).andExpect(status().isForbidden());
        mockMvc.perform(post("/logout").with(user(principal(ADMIN)))).andExpect(status().isForbidden());
    }

    @Test
    void logoutReturnsToLogin() throws Exception {
        mockMvc.perform(post("/logout").with(user(principal(ADMIN))).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));
    }

    private ResultActions login(String username, String password)
            throws Exception {
        return mockMvc.perform(post("/login").param("username", username).param("password", password).with(csrf()));
    }

    private AuthenticatedUser principal(RoleName role) {
        return new AuthenticatedUser(1L, "deneme", "ozet", true, List.of(role));
    }

    private void givenAccount(String username, boolean active) {
        Role role = new Role();
        role.setRoleName(ADMIN.name());
        UserRole userRole = new UserRole();
        userRole.setRole(role);
        User account = new User();
        account.setUserId(1L);
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(PASSWORD));
        account.setActive(active);
        account.getUserRoles().add(userRole);
        when(userRepository.findWithRolesByUsername(username)).thenReturn(Optional.of(account));
    }

    /** Yetki kuralı unutulmuş bir sayfayı temsil eder. */
    @TestComponent
    @RestController
    static class UnlistedController {

        @GetMapping("/unlisted")
        String show() {
            return "gorunmemeli";
        }

        @GetMapping("/admin/failing")
        String fail() {
            throw new IllegalStateException("gizli ayrinti");
        }
    }
}
