package com.example.devify_backend.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@AutoConfiguration
@ConditionalOnProperty(prefix = "devify.auth", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(AppProperties.class)
@EnableAsync
@org.springframework.scheduling.annotation.EnableScheduling
@ComponentScan(basePackages = "com.example.devify_backend")
@EntityScan(basePackages = "com.example.devify_backend")
@EnableJpaRepositories(basePackages = "com.example.devify_backend")
public class DevifyAuthAutoConfiguration {
}
