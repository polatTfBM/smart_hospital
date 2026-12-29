package com.polat.smarthospital.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.polat.smarthospital.config.SecurityConfig;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.security.DatabaseUserDetailsService;
import com.polat.smarthospital.security.UnlistedPageAuthorizationManager;
import com.polat.smarthospital.service.PatientActivationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Etkinleştirme ekranını ve herkese açık adresin sınırını veritabanı olmadan dener. */
@WebMvcTest({ActivationController.class, LoginController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, UnlistedPageAuthorizationManager.class})
class ActivationControllerTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";
    private static final String REJECTED =
            "Kimlik numarası veya etkinleştirme kodu geçersiz. Yeni kod için danışmaya başvurun.";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PatientActivationService activationService;
    @MockitoBean
    private UserRepository userRepository;

    @Test
    void pagesArePublicAndLinkedToEachOther() throws Exception {
        mockMvc.perform(get("/activate")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hesabınızı etkinleştirin")));
        mockMvc.perform(get("/login").param("activated", ""))
                .andExpect(content().string(containsString("Hesabınız etkinleştirildi. Giriş yapabilirsiniz.")))
                .andExpect(content().string(containsString("href=\"/activate\"")));
    }

    @Test
    void acceptedCodeRedirectsToLogin() throws Exception {
        when(activationService.activate(any())).thenReturn(true);
        mockMvc.perform(validForm().with(csrf())).andExpect(redirectedUrl("/login?activated"));
    }

    @Test
    void rejectedCodeGivesTheCommonMessageWithoutPassword() throws Exception {
        when(activationService.activate(any())).thenReturn(false);
        String page = mockMvc.perform(validForm().with(csrf())).andExpect(status().isOk())
                .andExpect(model().errorCount(1)).andReturn().getResponse().getContentAsString();
        assertThat(page).contains(REJECTED).doesNotContain(PASSWORD, "is-invalid");
    }

    @ParameterizedTest
    @ValueSource(strings = {DuplicateAccountException.USERNAME, DuplicateAccountException.EMAIL})
    void takenAccountInformationIsShownOnItsField(String field) throws Exception {
        when(activationService.activate(any())).thenThrow(new DuplicateAccountException(field));
        mockMvc.perform(validForm().with(csrf())).andExpect(model().attributeHasFieldErrors("form", field));
    }

    @Test
    void simultaneousConflictIsNotAServerError() throws Exception {
        when(activationService.activate(any())).thenThrow(new DataIntegrityViolationException("gizli ayrinti"));
        String page = mockMvc.perform(validForm().with(csrf())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("Kullanıcı adı veya e-posta kullanılıyor.").doesNotContain("gizli ayrinti");
    }

    @Test
    void invalidFormDoesNotReachTheService() throws Exception {
        String page = mockMvc.perform(post("/activate").with(csrf()).param("nationalId", "123").param("code", " ")
                        .param("password", PASSWORD).param("passwordRepeat", PASSWORD + "2"))
                .andExpect(model().attributeHasFieldErrors("form", "nationalId", "code", "username", "email",
                        "passwordRepeat"))
                .andReturn().getResponse().getContentAsString();
        assertThat(page).doesNotContain(PASSWORD);
        verify(activationService, never()).activate(any());
    }

    @Test
    void signedInUserIsSentHome() throws Exception {
        AuthenticatedUser patient = new AuthenticatedUser(1L, "hasta", "ozet", true, List.of(RoleName.PATIENT));
        mockMvc.perform(get("/activate").with(user(patient))).andExpect(redirectedUrl("/"));
        mockMvc.perform(validForm().with(user(patient)).with(csrf())).andExpect(redirectedUrl("/"));
        verify(activationService, never()).activate(any());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(validForm()).andExpect(status().isForbidden());
        verify(activationService, never()).activate(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/activate/", "/activate/admin", "/activates", "/patients/5/activation-code"})
    void onlyTheExactAddressIsPublic(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(redirectedUrl("/login"));
        mockMvc.perform(post(path).with(csrf())).andExpect(redirectedUrl("/login"));
        mockMvc.perform(put("/activate").with(csrf())).andExpect(redirectedUrl("/login"));
    }

    private static MockHttpServletRequestBuilder validForm() {
        return post("/activate").param("nationalId", "99999999960").param("code", "ABCDE-FGH23")
                .param("username", "deneme").param("email", "deneme@example.com")
                .param("password", PASSWORD).param("passwordRepeat", PASSWORD);
    }
}
