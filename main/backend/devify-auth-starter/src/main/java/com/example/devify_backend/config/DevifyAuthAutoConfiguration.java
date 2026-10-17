package com.example.devify_backend.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@AutoConfiguration
@ConditionalOnProperty(prefix = "devify.auth", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(AppProperties.class)
@AutoConfigurationPackage(basePackages = "com.example.devify_backend")
@ComponentScan(basePackages = "com.example.devify_backend")
public class DevifyAuthAutoConfiguration {
}
