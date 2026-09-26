package com.example.devify_backend.config;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.security.util.TokenGenerator;
import com.example.devify_backend.session.service.SessionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;

class DevifyAuthAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    DataSourceAutoConfiguration.class,
                    HibernateJpaAutoConfiguration.class,
                    MailSenderAutoConfiguration.class,
                    SecurityAutoConfiguration.class,
                    SecurityFilterAutoConfiguration.class,
                    OAuth2ClientAutoConfiguration.class,
                    DevifyAuthAutoConfiguration.class
            ));

    @Test
    @DisplayName("DevifyAutoConfiguration: Should load authentication beans successfully by default")
    void shouldLoadAuthenticationBeansByDefault() {
        this.contextRunner
                .withBean(ClientRegistrationRepository.class, () -> org.mockito.Mockito.mock(ClientRegistrationRepository.class))
                .withPropertyValues(
                        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
                        "spring.datasource.driver-class-name=org.h2.Driver",
                        "spring.datasource.username=sa",
                        "spring.datasource.password=",
                        "spring.mail.host=localhost",
                        "devify.jwt.secret=mySuperStrongJwtSecretKeyMustBe32BytesOrLonger",
                        "devify.mail.from=no-reply@devify.com"
                ).run(context -> {
            assertThat(context).hasSingleBean(AppProperties.class);
            assertThat(context).hasSingleBean(JwtService.class);
            assertThat(context).hasSingleBean(SessionService.class);
            assertThat(context).hasSingleBean(SecurityFilterChain.class);
        });
    }

    @Test
    @DisplayName("DevifyAutoConfiguration: custom MailService bean in consumer context should override default MailService")
    void customMailService_ShouldOverrideDefault() {
        MailService customMockMailService = org.mockito.Mockito.mock(MailService.class);
        this.contextRunner
                .withBean(ClientRegistrationRepository.class, () -> org.mockito.Mockito.mock(ClientRegistrationRepository.class))
                .withBean("mailService", MailService.class, () -> customMockMailService)
                .withPropertyValues(
                        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
                        "spring.datasource.driver-class-name=org.h2.Driver",
                        "spring.datasource.username=sa",
                        "spring.datasource.password=",
                        "spring.mail.host=localhost",
                        "devify.jwt.secret=mySuperStrongJwtSecretKeyMustBe32BytesOrLonger",
                        "devify.mail.from=no-reply@devify.com"
                ).run(context -> {
            assertThat(context).hasSingleBean(MailService.class);
            MailService actualMailService = org.springframework.test.util.AopTestUtils.getTargetObject(context.getBean(MailService.class));
            assertThat(actualMailService).isSameAs(customMockMailService);
        });
    }

    @Test
    @DisplayName("DevifyAutoConfiguration: custom TokenGenerator bean in consumer context should override default TokenGenerator")
    void customTokenGenerator_ShouldOverrideDefault() {
        TokenGenerator customTokenGenerator = new TokenGenerator();
        this.contextRunner
                .withBean(ClientRegistrationRepository.class, () -> org.mockito.Mockito.mock(ClientRegistrationRepository.class))
                .withBean("tokenGenerator", TokenGenerator.class, () -> customTokenGenerator)
                .withPropertyValues(
                        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
                        "spring.datasource.driver-class-name=org.h2.Driver",
                        "spring.datasource.username=sa",
                        "spring.datasource.password=",
                        "spring.mail.host=localhost",
                        "devify.jwt.secret=mySuperStrongJwtSecretKeyMustBe32BytesOrLonger",
                        "devify.mail.from=no-reply@devify.com"
                ).run(context -> {
            assertThat(context).hasSingleBean(TokenGenerator.class);
            assertThat(context.getBean(TokenGenerator.class)).isSameAs(customTokenGenerator);
        });
    }

    @Test
    @DisplayName("DevifyAutoConfiguration: Should skip auto-configuration when devify.auth.enabled=false")
    void shouldSkipAutoConfigurationWhenDisabled() {
        this.contextRunner.withPropertyValues(
                "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "devify.auth.enabled=false"
        ).run(context -> {
            assertThat(context).doesNotHaveBean(AppProperties.class);
            assertThat(context).doesNotHaveBean(JwtService.class);
            assertThat(context).doesNotHaveBean(SessionService.class);
            assertThat(context).doesNotHaveBean(SecurityFilterChain.class);
        });
    }
}
