package com.example.devify_backend.user.service;

import com.example.devify_backend.auth.dto.UpdateRoleResponse;
import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.exception.userException.UserAlreadyExistsException;
import com.example.devify_backend.exception.userException.UserNotFoundException;
import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.dto.UpdateRoleRequest;
import com.example.devify_backend.user.dto.UserResponse;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.verification.service.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private VerificationService verificationService;

    @Mock
    private MailService mailService;

    @Spy
    private AppProperties appProperties = new AppProperties();

    @InjectMocks
    private UserService userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        appProperties.setBaseUrl("http://localhost:8080");

        testUser = new User();
        testUser.setId(1L);
        testUser.setName("Jane Doe");
        testUser.setEmail("jane@example.com");
        testUser.setPassword("encodedPassword123");
        testUser.setRole(Role.USER);
        testUser.setEnabled(false);
        testUser.setEmailVerified(false);
    }

    // =========================================================================
    // createUser() Tests
    // =========================================================================

    @Test
    @DisplayName("createUser: Should create user, generate token, and send verification email when request is valid")
    void createUser_WhenValidRequest_ShouldSaveUserGenerateTokenAndSendVerificationEmail() {
        // Arrange
        CreateUserRequest request = new CreateUserRequest();
        request.name = "Jane Doe";
        request.email = "jane@example.com";
        request.password = "RawPassword123!";

        EmailVerificationToken mockToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .token("mock-verification-token")
                .rawOtp("123456")
                .user(testUser)
                .build();

        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("RawPassword123!")).thenReturn("encodedPassword123");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(verificationService.createVerificationToken(testUser)).thenReturn(mockToken);

        // Act
        UserResponse response = userService.createUser(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("Jane Doe", response.name());
        assertEquals("jane@example.com", response.email());
        assertEquals(Role.USER, response.role());
        assertFalse(response.enabled());
        assertFalse(response.emailVerified());

        String expectedLink = "http://localhost:8080" + SecurityConstants.VERIFY_EMAIL_ENDPOINT + "mock-verification-token";
        verify(mailService, times(1)).sendVerificationEmail("jane@example.com", expectedLink, "123456");
    }

    @Test
    @DisplayName("createUser: Should always assign USER role even for the first user")
    void createUser_WhenFirstUser_ShouldStillAssignUserRole() {
        // Arrange
        CreateUserRequest request = new CreateUserRequest();
        request.name = "Root Admin";
        request.email = "admin@example.com";
        request.password = "RawPassword123!";

        User savedUser = new User();
        savedUser.setId(1L);
        savedUser.setName("Root Admin");
        savedUser.setEmail("admin@example.com");
        savedUser.setRole(Role.USER);
        savedUser.setEnabled(false);
        savedUser.setEmailVerified(false);

        EmailVerificationToken mockToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .token("mock-admin-token")
                .rawOtp("654321")
                .user(savedUser)
                .build();

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("RawPassword123!")).thenReturn("encodedPassword123");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(verificationService.createVerificationToken(savedUser)).thenReturn(mockToken);

        // Act
        UserResponse response = userService.createUser(request);

        // Assert — admin creation is now handled by AdminBootstrapInitializer, not registration
        assertNotNull(response);
        assertEquals(Role.USER, response.role());
        verify(userRepository, never()).count();
    }

    @Test
    @DisplayName("createUser: Should throw UserAlreadyExistsException when email is already registered")
    void createUser_WhenEmailAlreadyExists_ShouldThrowUserAlreadyExistsException() {
        // Arrange
        CreateUserRequest request = new CreateUserRequest();
        request.name = "Jane Doe";
        request.email = "jane@example.com";
        request.password = "RawPassword123!";

        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(testUser));

        // Act & Assert
        UserAlreadyExistsException exception = assertThrows(
                UserAlreadyExistsException.class,
                () -> userService.createUser(request)
        );

        assertEquals("Email already registered", exception.getMessage());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
        verify(verificationService, never()).createVerificationToken(any());
        verify(mailService, never()).sendVerificationEmail(anyString(), anyString(), anyString());
    }

    // =========================================================================
    // updateRole() Tests
    // =========================================================================

    @Test
    @DisplayName("updateRole: Should update user role when user exists")
    void updateRole_WhenUserExists_ShouldUpdateRoleAndReturnResponse() {
        // Arrange
        UpdateRoleRequest request = new UpdateRoleRequest(Role.ADMIN);

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        UpdateRoleResponse response = userService.updateRole(1L, request);

        // Assert
        assertNotNull(response);
        assertEquals("Role updated successfully", response.getMessage());
        assertEquals(Role.ADMIN, response.getRole());
        assertEquals(Role.ADMIN, testUser.getRole());
        verify(userRepository, times(1)).save(testUser);
    }

    @Test
    @DisplayName("updateRole: Should throw UserNotFoundException when user ID does not exist")
    void updateRole_WhenUserNotFound_ShouldThrowUserNotFoundException() {
        // Arrange
        UpdateRoleRequest request = new UpdateRoleRequest(Role.ADMIN);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        UserNotFoundException exception = assertThrows(
                UserNotFoundException.class,
                () -> userService.updateRole(99L, request)
        );

        assertEquals("User Not Found", exception.getMessage());
        verify(userRepository, never()).save(any());
    }
}
