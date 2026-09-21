package com.example.devify_backend.user.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public AdminBootstrapInitializer(UserRepository userRepository,
                                    PasswordEncoder passwordEncoder,
                                    AppProperties appProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Admin adminConfig = appProperties.getAdmin();
        if (adminConfig == null || adminConfig.getEmail() == null || adminConfig.getEmail().isBlank()) {
            return;
        }

        String email = adminConfig.getEmail().trim().toLowerCase();
        if (adminConfig.getPassword() == null || adminConfig.getPassword().isBlank()) {
            log.warn("devify.auth.bootstrap: Admin email configured ({}) but no password specified in devify.admin.password. Admin bootstrapping skipped for security.", email);
            return;
        }

        if (userRepository.findByEmail(email).isEmpty()) {
            User admin = new User();
            admin.setName(adminConfig.getName() != null && !adminConfig.getName().isBlank() 
                    ? adminConfig.getName() 
                    : "Devify Admin");
            admin.setEmail(email);
            admin.setPassword(passwordEncoder.encode(adminConfig.getPassword().trim()));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            admin.setEmailVerified(true);
            userRepository.save(admin);
            log.info("devify.auth.bootstrap: Initialized initial administrator account: {}", email);
        }
    }
}
