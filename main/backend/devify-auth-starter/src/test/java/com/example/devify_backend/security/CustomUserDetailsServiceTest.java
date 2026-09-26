package com.example.devify_backend.security;

import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("UserDetails: disabled user should return isEnabled() == false")
    void disabledUser_ShouldReflectInUserDetails() {
        User user = new User();
        user.setEmail("disabled@example.com");
        user.setPassword("secret");
        user.setRole(Role.USER);
        user.setEnabled(false);

        when(userRepository.findByEmail("disabled@example.com")).thenReturn(Optional.of(user));
        UserDetails userDetails = customUserDetailsService.loadUserByUsername("disabled@example.com");

        assertFalse(userDetails.isEnabled());
    }

    @Test
    @DisplayName("UserDetails: enabled user should return isEnabled() == true")
    void enabledUser_ShouldReflectInUserDetails() {
        User user = new User();
        user.setEmail("enabled@example.com");
        user.setPassword("secret");
        user.setRole(Role.USER);
        user.setEnabled(true);

        when(userRepository.findByEmail("enabled@example.com")).thenReturn(Optional.of(user));
        UserDetails userDetails = customUserDetailsService.loadUserByUsername("enabled@example.com");

        assertTrue(userDetails.isEnabled());
    }
}
