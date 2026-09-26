package com.example.devify_backend.config;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.util.TokenGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class DevifyCoreServicesConfig {

    @Bean
    @ConditionalOnMissingBean(MailService.class)
    public MailService mailService(JavaMailSender mailSender, AppProperties appProperties) {
        return new MailService(mailSender, appProperties);
    }

    @Bean
    @ConditionalOnMissingBean(TokenGenerator.class)
    public TokenGenerator tokenGenerator() {
        return new TokenGenerator();
    }
}
