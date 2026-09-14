package com.example.devify_backend.consumer;

import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.devify_backend.mail.service.MailService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DevifyCoreFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MailService mailService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("E2E Flow: Registration, Login, Profile (/auth/me), CORS Preflight, and Password Change")
    void testCompleteCoreFlow() throws Exception {
        // 1. Unified Registration: POST /auth/register
        String registerPayload = """
            {
                "name": "Alex Mercer",
                "email": "alex@example.com",
                "password": "Password123!"
            }
            """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.name").value("Alex Mercer"))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        // Enable user directly for login testing
        User user = userRepository.findByEmail("alex@example.com").orElseThrow();
        user.setEnabled(true);
        user.setEmailVerified(true);
        userRepository.save(user);

        // 2. Login: POST /auth/login
        String loginPayload = """
            {
                "email": "alex@example.com",
                "password": "Password123!"
            }
            """;

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        assertNotNull(accessToken);

        // 3. User Profile: GET /auth/me with Bearer token
        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.name").value("Alex Mercer"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.emailVerified").value(true));

        // 4. User Profile via alias: GET /users/me
        mockMvc.perform(get("/users/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.name").value("Alex Mercer"));

        // 5. CORS Preflight: OPTIONS /auth/me with Origin: http://localhost:5173
        mockMvc.perform(options("/auth/me")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        // 6. Change Password: POST /auth/change-password with wrong current password -> 401
        String wrongPassPayload = """
            {
                "currentPassword": "WrongPassword999!",
                "newPassword": "NewPassword456!"
            }
            """;
        mockMvc.perform(post("/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPassPayload))
                .andExpect(status().isUnauthorized());

        // 7. Change Password: with same password -> 400 Bad Request
        String samePassPayload = """
            {
                "currentPassword": "Password123!",
                "newPassword": "Password123!"
            }
            """;
        mockMvc.perform(post("/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samePassPayload))
                .andExpect(status().isBadRequest());

        // 8. Change Password: valid change -> 200 OK
        String validChangePayload = """
            {
                "currentPassword": "Password123!",
                "newPassword": "NewPassword456!"
            }
            """;
        mockMvc.perform(post("/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validChangePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 9. Verify old password fails to log in -> 401
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isUnauthorized());

        // 10. Verify new password succeeds to log in -> 200 OK
        String newLoginPayload = """
            {
                "email": "alex@example.com",
                "password": "NewPassword456!"
            }
            """;
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newLoginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
