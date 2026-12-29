package com.polat.smarthospital.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import com.polat.smarthospital.config.SecurityConfig;
import com.polat.smarthospital.dto.RoleView;
import com.polat.smarthospital.dto.UserDetailView;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.dto.UserView;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.AccountRuleException;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.security.DatabaseUserDetailsService;
import com.polat.smarthospital.security.UnlistedPageAuthorizationManager;
import com.polat.smarthospital.service.UserManagementService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Kullanıcı ve rol ekranlarını veritabanı olmadan dener. */
@WebMvcTest({UserController.class, RoleController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, UnlistedPageAuthorizationManager.class})
class UserControllerTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private UserManagementService userService;
    @MockitoBean
    private UserRepository userRepository;

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void onlyAdminOpensUserAndRolePages(RoleName role) throws Exception {
        givenUsers();
        int expected = role == RoleName.ADMIN ? 200 : 403;
        for (String path : List.of("/admin/users", "/admin/users/new", "/admin/users/2", "/admin/users/2/edit",
                "/admin/roles")) {
            mockMvc.perform(get(path).with(as(role))).andExpect(status().is(expected));
        }
        int expectedPost = role == RoleName.ADMIN ? 302 : 403;
        for (String action : List.of("activate", "deactivate", "delete")) {
            mockMvc.perform(post("/admin/users/2/" + action).with(as(role)).with(csrf()))
                    .andExpect(status().is(expectedPost));
        }
    }

    @Test
    void listHidesDeleteForOwnAccountAndKeepsStatusFilterInLinks() throws Exception {
        givenUsers();
        mockMvc.perform(get("/admin/users").param("status", "active").with(as(RoleName.ADMIN)))
                .andExpect(content().string(containsString("/admin/users/2/delete")))
                .andExpect(content().string(not(containsString("/admin/users/1/delete"))))
                .andExpect(content().string(containsString("/admin/users?status=active&amp;q=")));
    }

    @Test
    void doctorRoleIsNotOfferedForNewAccount() throws Exception {
        mockMvc.perform(get("/admin/users/new").with(as(RoleName.ADMIN)))
                .andExpect(content().string(containsString("value=\"PATIENT\"")))
                .andExpect(content().string(not(containsString("value=\"DOCTOR\""))))
                .andExpect(content().string(containsString("/doctors/new")));
    }

    @Test
    void duplicateIsShownOnFieldWithoutReturningPasswords() throws Exception {
        when(userService.create(any())).thenThrow(new DuplicateAccountException("email"));
        mockMvc.perform(validForm()).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "email"))
                .andExpect(content().string(containsString("yeni@example.com")))
                .andExpect(content().string(not(containsString(PASSWORD))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"kisa", "        ", "şşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşşş"})
    void invalidPasswordIsRejected(String password) throws Exception {
        mockMvc.perform(post("/admin/users").with(as(RoleName.ADMIN)).with(csrf()).param("username", "yeni")
                        .param("email", "yeni@example.com").param("role", "RECEPTIONIST")
                        .param("password", password).param("passwordRepeat", password))
                .andExpect(model().attributeHasFieldErrors("form", "password"));
        verify(userService, never()).create(any());
    }

    @Test
    void differentPasswordRepeatIsRejected() throws Exception {
        givenUsers();
        String body = mockMvc.perform(post("/admin/users/2/password").with(as(RoleName.ADMIN)).with(csrf())
                        .param("password", PASSWORD).param("passwordRepeat", PASSWORD + "2"))
                .andExpect(model().attributeHasFieldErrors("passwordForm", "passwordRepeat"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("Parolalar aynı değil.").doesNotContain(PASSWORD);
        verify(userService, never()).changePassword(any(), any());
    }

    @Test
    void validFormRedirectsToList() throws Exception {
        mockMvc.perform(validForm()).andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    void brokenRuleIsExplained() throws Exception {
        doThrow(new AccountRuleException("Kural.")).when(userService).delete(2L, 1L);
        mockMvc.perform(post("/admin/users/2/delete").with(as(RoleName.ADMIN)).with(csrf()))
                .andExpect(redirectedUrl("/admin/users")).andExpect(flash().attribute("errorMessage", "Kural."));
    }

    private MockHttpServletRequestBuilder validForm() {
        return post("/admin/users").with(as(RoleName.ADMIN)).with(csrf()).param("username", "yeni")
                .param("email", "yeni@example.com").param("role", "RECEPTIONIST")
                .param("password", PASSWORD).param("passwordRepeat", PASSWORD);
    }

    private void givenUsers() {
        UserView self = view(1L, "yonetici", RoleName.ADMIN);
        UserView other = view(2L, "diger", RoleName.RECEPTIONIST);
        when(userService.search(any())).thenReturn(new PageImpl<>(List.of(self, other)));
        when(userService.getDetail(2L)).thenReturn(new UserDetailView(other, null, null, null, null));
        when(userService.getForm(2L)).thenReturn(new UserForm());
        when(userService.getRoles()).thenReturn(List.of(new RoleView(RoleName.ADMIN, "Yetki", 1)));
    }

    private static UserView view(Long id, String username, RoleName role) {
        return new UserView(id, username, username + "@example.com", List.of(role), true, LocalDateTime.now());
    }

    private static RequestPostProcessor as(RoleName role) {
        return user(new AuthenticatedUser(1L, "yonetici", "ozet", true, List.of(role)));
    }
}
