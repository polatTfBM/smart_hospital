package com.polat.smarthospital.config;

import java.io.IOException;
import java.io.InputStream;

import com.polat.smarthospital.service.TriageRules;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import tools.jackson.databind.json.JsonMapper;

/** Şikâyet yönlendirme kurallarını yükler. */
@Configuration
public class TriageConfig {

    @Bean
    TriageRules triageRules(@Value("classpath:triage/rules.json") Resource rules, JsonMapper jsonMapper)
            throws IOException {
        try (InputStream input = rules.getInputStream()) {
            return jsonMapper.readValue(input, TriageRules.class);
        }
    }
}
