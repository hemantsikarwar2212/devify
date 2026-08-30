package com.example.devify_backend.integration;

import com.example.devify_backend.auth.dto.LoginRequest;
import com.example.devify_backend.auth.dto.LogoutRequest;
import com.example.devify_backend.auth.dto.RefreshRequest;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.repository.EmailVerificationTokenRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class AuthWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailVerificationTokenRepository tokenRepository;

    @MockitoBean
    private MailService mailService;

    @BeforeEach
    void cleanUp() {
        tokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration: Full Auth Cycle (Register -> Unverified Login Fails -> Verify Email -> Login -> Refresh -> Logout -> Expired Refresh Fails)")
    void fullAuthWorkflow_ShouldPassAllStages() throws Exception {
        // 1. Register User
        CreateUserRequest registerReq = new CreateUserRequest();
        registerReq.name = "Integration Test User";
        registerReq.email = "integration@example.com";
        registerReq.password = "SecurePass123!";

        mockMvc.perform(post("/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("integration@example.com"))
                .andExpect(jsonPath("$.enabled").value(false));

        // 2. Login Before Email Verification -> Should Fail with 403 Forbidden
        LoginRequest loginReq = new LoginRequest();
        loginReq.email = "integration@example.com";
        loginReq.password = "SecurePass123!";

        mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isForbidden());

        // 3. Retrieve Verification Token from DB and Verify Email
        EmailVerificationToken token = tokenRepository.findAll().get(0);
        mockMvc.perform(get("/auth/verify").param("token", token.getToken()))
                .andExpect(status().isOk());

        // 4. Login After Email Verification -> Should Succeed
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andReturn();

        String loginResponseBody = loginResult.getResponse().getContentAsString();
        String initialRefreshToken = objectMapper.readTree(loginResponseBody).get("refreshToken").asText();

        // 5. Refresh Token -> Should Rotate Tokens
        RefreshRequest refreshReq = new RefreshRequest();
        refreshReq.setRefreshToken(initialRefreshToken);

        MvcResult refreshResult = mockMvc.perform(post("/auth/refresh")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andReturn();

        String refreshResponseBody = refreshResult.getResponse().getContentAsString();
        String newRefreshToken = objectMapper.readTree(refreshResponseBody).get("refreshToken").asText();

        // 6. Logout using new Refresh Token
        LogoutRequest logoutReq = new LogoutRequest();
        logoutReq.setRefreshToken(newRefreshToken);

        mockMvc.perform(post("/auth/logout")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logoutReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        // 7. Attempt Refreshing with Revoked Token -> Should Fail with 401 Unauthorized
        mockMvc.perform(post("/auth/refresh")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(logoutReq)))
                .andExpect(status().isUnauthorized());
    }
}
