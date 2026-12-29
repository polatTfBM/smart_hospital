package com.polat.smarthospital.config;

import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.service.UserAccountService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Hiç yönetici yoksa ilk yönetici hesabını açar.
 * Bilgiler yalnızca ortam değişkenlerinden gelir; biri bile boşsa hiçbir şey yapılmaz.
 */
@Slf4j
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserAccountService userAccountService;
    private final String username;
    private final String email;
    private final String password;

    public AdminAccountInitializer(UserAccountService userAccountService,
                                   @Value("${app.admin.username:}") String username,
                                   @Value("${app.admin.email:}") String email,
                                   @Value("${app.admin.password:}") String password) {
        this.userAccountService = userAccountService;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(email) || !StringUtils.hasText(password)
                || userAccountService.hasAdministrator()) {
            return;
        }
        userAccountService.createAccount(username, email, password, RoleName.ADMIN);
        log.info("İlk yönetici hesabı açıldı.");
    }
}
