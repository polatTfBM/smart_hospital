package com.polat.smarthospital.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.config.SecurityConfig;
import com.polat.smarthospital.controller.HomeController;
import com.polat.smarthospital.controller.LoginController;
import com.polat.smarthospital.entity.Role;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.dto.DashboardView;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.service.DashboardService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Erişimi değişen hesabın açık oturumlarının kapandığını sınar. */
@WebMvcTest({LoginController.class, HomeController.class})
@Import({SecurityConfig.class, DatabaseUserDetailsService.class, UnlistedPageAuthorizationManager.class,
        AccountSessionTerminator.class})
class AccountSessionTests {

    private static final String PASSWORD = "Deneme-Parolasi-1";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AccountSessionTerminator terminator;
    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private DashboardService dashboardService;

    @BeforeEach
    void giveEmptyDashboard() {
        when(dashboardService.getForAdmin())
                .thenReturn(new DashboardView(List.of(), List.of(), List.of(), List.of()));
    }

    @Test
    void everySessionOfChangedAccountIsClosedAndOthersStay() throws Exception {
        givenAccount(1L, "birinci");
        givenAccount(2L, "ikinci");
        MockHttpSession first = login("birinci");
        MockHttpSession second = login("birinci");
        MockHttpSession other = login("ikinci");
        mockMvc.perform(get("/admin").session(first)).andExpect(status().isOk());
        mockMvc.perform(get("/admin").session(second)).andExpect(status().isOk());

        terminator.onAccessChanged(new AccountAccessChangedEvent(1L));

        mockMvc.perform(get("/admin").session(first)).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/admin").session(second)).andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/admin").session(other)).andExpect(status().isOk());
    }

    @Test
    void principalEqualityDependsOnUsername() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "ayni", "ozet", true, List.of(RoleName.ADMIN));
        assertThat(user).isEqualTo(new AuthenticatedUser(1L, "ayni", "baska", true, List.of(RoleName.PATIENT)))
                .hasSameHashCodeAs(new AuthenticatedUser(1L, "ayni", "baska", true, List.of(RoleName.PATIENT)))
                .isNotEqualTo(new AuthenticatedUser(1L, "farkli", "ozet", true, List.of(RoleName.ADMIN)));
    }

    private MockHttpSession login(String username) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").session(session).param("username", username).param("password", PASSWORD)
                .with(csrf())).andExpect(redirectedUrl("/"));
        return session;
    }

    private void givenAccount(Long id, String username) {
        Role role = new Role();
        role.setRoleName(RoleName.ADMIN.name());
        UserRole userRole = new UserRole();
        userRole.setRole(role);
        User account = new User();
        account.setUserId(id);
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(PASSWORD));
        account.getUserRoles().add(userRole);
        when(userRepository.findWithRolesByUsername(username)).thenReturn(Optional.of(account));
    }
}
