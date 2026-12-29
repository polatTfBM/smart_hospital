package com.polat.smarthospital.config;

import static com.polat.smarthospital.enums.RoleName.ADMIN;
import static com.polat.smarthospital.enums.RoleName.DOCTOR;
import static com.polat.smarthospital.enums.RoleName.PATIENT;
import static com.polat.smarthospital.enums.RoleName.RECEPTIONIST;

import com.polat.smarthospital.security.UnlistedPageAuthorizationManager;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/** Giriş, çıkış ve rol bazlı sayfa yetkileri. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UnlistedPageAuthorizationManager unlistedPages,
                                            SessionRegistry sessionRegistry) throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/login", "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        // Hasta kaydı; çalışan hesaplarını yalnızca yönetici açar
                        .requestMatchers(HttpMethod.GET, "/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/register").permitAll()
                        // Hastanede kaydı olan hasta, danışmadan aldığı kodla hesabını açar
                        .requestMatchers(HttpMethod.GET, "/activate").permitAll()
                        .requestMatchers(HttpMethod.POST, "/activate").permitAll()
                        .requestMatchers("/").authenticated()

                        // Role özel alanlar
                        .requestMatchers("/admin/**").hasRole(ADMIN.name())
                        .requestMatchers("/doctor/**").hasRole(DOCTOR.name())
                        .requestMatchers("/receptionist/**").hasRole(RECEPTIONIST.name())
                        .requestMatchers("/patient/**").hasRole(PATIENT.name())

                        // Hasta ve randevu: resepsiyonist kayıt silemez
                        .requestMatchers("/patients/*/delete", "/appointments/*/delete").hasRole(ADMIN.name())
                        .requestMatchers("/patients/**", "/appointments/**")
                        .hasAnyRole(ADMIN.name(), RECEPTIONIST.name())

                        // Doktor ve bölüm: resepsiyonist yalnızca listeler ve detay görür
                        .requestMatchers("/doctors/new", "/doctors/*/edit",
                                "/departments/new", "/departments/*/edit").hasRole(ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/doctors/**", "/departments/**")
                        .hasAnyRole(ADMIN.name(), RECEPTIONIST.name())
                        .requestMatchers("/doctors/**", "/departments/**").hasRole(ADMIN.name())

                        // Kuralı yazılmamış sayfa hiçbir role açılmaz
                        .anyRequest().access(unlistedPages))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/")
                        .failureUrl("/login?error"))
                // Sayı sınırı yoktur (-1); kayıt, yöneticinin açık oturumu kapatabilmesi içindir
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/login"))
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .deleteCookies("JSESSIONID"));
        return http.build();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Kapanan oturumların kayıttan düşmesini sağlar. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
