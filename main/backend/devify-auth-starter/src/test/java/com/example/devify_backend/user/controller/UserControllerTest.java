package com.example.devify_backend.user.controller;

import com.example.devify_backend.auth.dto.UpdateRoleResponse;
import com.example.devify_backend.security.CustomUserDetailsService;
import com.example.devify_backend.security.JwtAuthenticationEntryPoint;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.security.SecurityConfig;
import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.dto.UpdateRoleRequest;
import com.example.devify_backend.user.dto.UserResponse;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.devify_backend.security.JwtAuthenticationEntryPoint;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationSuccessHandler oauth2SuccessHandler;

    @MockitoBean
    private com.example.devify_backend.security.oauth2.handler.OAuth2AuthenticationFailureHandler oauth2FailureHandler;

    // =========================================================================
    // POST /users (Registration)
    // =========================================================================

    @Test
    @DisplayName("POST /users: Should return 201 Created and UserResponse when registration request is valid")
    void createUser_WhenValidRequest_ShouldReturn201Created() throws Exception {
        CreateUserRequest request = new CreateUserRequest();
        request.name = "John Doe";
        request.email = "john@example.com";
        request.password = "ValidPass123!";

        UserResponse userResponse = new UserResponse(1L, "John Doe", "john@example.com", Role.USER, false, false);
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(userResponse);

        mockMvc.perform(post("/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));

        verify(userService, times(1)).createUser(any(CreateUserRequest.class));
    }

    @Test
    @DisplayName("POST /users: Should return 400 Bad Request when request body validation fails")
    void createUser_WhenInvalidRequest_ShouldReturn400BadRequest() throws Exception {
        CreateUserRequest request = new CreateUserRequest();
        request.name = "";
        request.email = "not-an-email";
        request.password = "weak";

        mockMvc.perform(post("/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any());
    }

    // =========================================================================
    // GET /users/profile
    // =========================================================================

    @Test
    @WithMockUser
    @DisplayName("GET /users/profile: Should return 200 OK when authenticated")
    void profile_WhenAuthenticated_ShouldReturn200OK() throws Exception {
        mockMvc.perform(get("/users/profile"))
                .andExpect(status().isOk())
                .andExpect(content().string("Protected Profile API"));
    }

    @Test
    @DisplayName("GET /users/profile: Should return 401 Unauthorized when unauthenticated")
    void profile_WhenUnauthenticated_ShouldReturn401Unauthorized() throws Exception {
        mockMvc.perform(get("/users/profile"))
                .andExpect(status().isUnauthorized());
    }

    // =========================================================================
    // GET /users/me
    // =========================================================================

    @Test
    @WithMockUser(username = "current@example.com")
    @DisplayName("GET /users/me: Should return current user response when authenticated")
    void currentUser_WhenAuthenticated_ShouldReturnUserResponse() throws Exception {
        UserResponse mockResponse = new UserResponse(1L, "Current User", "current@example.com", Role.USER, true, true);
        when(userService.getUserByEmail("current@example.com")).thenReturn(mockResponse);

        mockMvc.perform(get("/users/me").with(user("current@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("current@example.com"))
                .andExpect(jsonPath("$.name").value("Current User"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    // =========================================================================
    // GET /users/admin
    // =========================================================================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /users/admin: Should return 200 OK when caller has ADMIN role")
    void adminOnly_WhenUserIsAdmin_ShouldReturn200OK() throws Exception {
        mockMvc.perform(get("/users/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string("Welcome Admin"));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /users/admin: Should return 403 Forbidden when caller has USER role")
    void adminOnly_WhenUserIsNotAdmin_ShouldReturn403Forbidden() throws Exception {
        mockMvc.perform(get("/users/admin"))
                .andExpect(status().isForbidden());
    }

    // =========================================================================
    // PUT /users/{id}/role
    // =========================================================================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /users/{id}/role: Should update role and return 200 OK when caller is ADMIN")
    void updateRole_WhenUserIsAdmin_ShouldUpdateRole() throws Exception {
        UpdateRoleRequest request = new UpdateRoleRequest(Role.ADMIN);
        UpdateRoleResponse response = new UpdateRoleResponse("Role updated successfully", Role.ADMIN);

        when(userService.updateRole(eq(1L), any(UpdateRoleRequest.class))).thenReturn(response);

        mockMvc.perform(put("/users/1/role")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Role updated successfully"))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        verify(userService, times(1)).updateRole(eq(1L), any(UpdateRoleRequest.class));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("PUT /users/{id}/role: Should return 403 Forbidden when caller is not ADMIN")
    void updateRole_WhenUserIsNotAdmin_ShouldReturn403Forbidden() throws Exception {
        UpdateRoleRequest request = new UpdateRoleRequest(Role.ADMIN);

        mockMvc.perform(put("/users/1/role")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verify(userService, never()).updateRole(anyLong(), any());
    }
}
