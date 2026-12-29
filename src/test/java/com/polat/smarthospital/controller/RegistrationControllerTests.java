package com.polat.smarthospital.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;

import com.polat.smarthospital.config.SecurityConfig;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.RegistrationRejectedException;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.security.DatabaseUserDetailsService;
import com.polat.smarthospital.security.UnlistedPageAuthorizationManager;
import com.polat.smarthospital.service.PatientRegistrationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Hasta kayıt ekranını ve herkese açık adreslerin sınırını veritabanı olmadan dener. */
@WebMvcTest({RegistrationController.class, LoginController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, UnlistedPageAuthorizationManager.class})
class RegistrationControllerTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";
    private static final String REJECTED = "Bu bilgilerle çevrimiçi kayıt yapılamadı.";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PatientRegistrationService registrationService;
    @MockitoBean
    private UserRepository userRepository;

    /** Kontrolde bulunan çakışma ile eş zamanlı kayıtta veritabanından dönen hatalar. */
    static Stream<RuntimeException> rejections() {
        return Stream.of(new RegistrationRejectedException(),
                new DuplicateAccountException(DuplicateAccountException.EMAIL),
                new DataIntegrityViolationException("gizli ayrinti"),
                new UncategorizedSQLException("CALL", null, new SQLException("gizli ayrinti", "P0001")));
    }

    @Test
    void pagesArePublicAndLinkedToEachOther() throws Exception {
        mockMvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("yalnızca hastalar içindir")))
                .andExpect(content().string(containsString("href=\"/login\"")));
        mockMvc.perform(get("/login").param("registered", "")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Kaydınız oluşturuldu. Giriş yapabilirsiniz.")))
                .andExpect(content().string(containsString("href=\"/register\"")));
    }

    @Test
    void validFormRedirectsToLogin() throws Exception {
        mockMvc.perform(validForm().with(csrf())).andExpect(redirectedUrl("/login?registered"));
    }

    @ParameterizedTest
    @MethodSource("rejections")
    void everyIdentityConflictGivesTheSameAnswer(RuntimeException rejection) throws Exception {
        doThrow(rejection).when(registrationService).register(any());
        String page = mockMvc.perform(validForm().with(csrf())).andExpect(status().isOk())
                .andExpect(model().errorCount(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains(REJECTED).doesNotContain(PASSWORD, "gizli ayrinti", "is-invalid");
    }

    @Test
    void takenUsernameIsShownOnItsField() throws Exception {
        doThrow(new DuplicateAccountException(DuplicateAccountException.USERNAME))
                .when(registrationService).register(any());
        mockMvc.perform(validForm().with(csrf()))
                .andExpect(model().attributeHasFieldErrors("form", "username"));
    }

    @Test
    void invalidFormIsNotSavedAndPasswordIsNotReturned() throws Exception {
        String page = mockMvc.perform(post("/register").with(csrf()).param("nationalId", "123")
                        .param("password", PASSWORD).param("passwordRepeat", PASSWORD + "2").param("email", ""))
                .andExpect(model().attributeHasFieldErrors("form", "firstName", "lastName", "nationalId",
                        "birthDate", "gender", "phone", "email", "username", "passwordRepeat"))
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("E-posta zorunludur.").doesNotContain(PASSWORD);
        verify(registrationService, never()).register(any());
    }

    @Test
    void signedInUserIsSentHome() throws Exception {
        AuthenticatedUser patient = new AuthenticatedUser(1L, "hasta", "ozet", true, List.of(RoleName.PATIENT));
        mockMvc.perform(get("/register").with(user(patient))).andExpect(redirectedUrl("/"));
        mockMvc.perform(validForm().with(user(patient)).with(csrf())).andExpect(redirectedUrl("/"));
        verify(registrationService, never()).register(any());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(validForm()).andExpect(status().isForbidden());
        verify(registrationService, never()).register(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/register/", "/register/admin", "/registers", "/admin/users/new", "/doctors/new",
            "/patients/new"})
    void onlyTheExactAddressIsPublic(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(redirectedUrl("/login"));
        mockMvc.perform(post(path).with(csrf())).andExpect(redirectedUrl("/login"));
    }

    @Test
    void otherMethodsAndStaffAccountCreationStayClosedToVisitors() throws Exception {
        mockMvc.perform(put("/register").with(csrf())).andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/admin/users").with(csrf()).param("role", "ADMIN"))
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/doctors").with(csrf())).andExpect(redirectedUrl("/login"));
    }

    private static MockHttpServletRequestBuilder validForm() {
        return post("/register").param("firstName", "Deneme").param("lastName", "Hasta")
                .param("nationalId", "99999999960").param("birthDate", "1990-01-01").param("gender", "Diğer")
                .param("phone", "0500 000 00 00").param("email", "deneme@example.com")
                .param("username", "deneme").param("password", PASSWORD).param("passwordRepeat", PASSWORD);
    }
}
