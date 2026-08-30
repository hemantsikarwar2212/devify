package com.example.devify_backend.consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConsumerSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("ConsumerSecurity: GET /api/public/products - Should bypass security and return HTTP 200")
    void getPublicProducts_ShouldBypassSecurity() throws Exception {
        mockMvc.perform(get("/api/public/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Laptop Pro"));
    }

    @Test
    @DisplayName("ConsumerSecurity: GET /api/profile (unauthenticated) - Should return HTTP 401 Unauthorized")
    void getProfile_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ConsumerSecurity: GET /api/profile (authenticated as USER) - Should return HTTP 200")
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getProfile_Authenticated_ShouldReturn200() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    @DisplayName("ConsumerSecurity: GET /api/admin (unauthenticated) - Should return HTTP 401 Unauthorized")
    void getAdmin_Unauthenticated_ShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ConsumerSecurity: GET /api/admin (authenticated as USER) - Should return HTTP 403 Forbidden")
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getAdmin_AsUser_ShouldReturn403() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ConsumerSecurity: GET /api/admin (authenticated as ADMIN) - Should return HTTP 200")
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void getAdmin_AsAdmin_ShouldReturn200() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Welcome Admin to the Devify Secure Console"));
    }
}
