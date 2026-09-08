package com.example.devify_backend.security.oauth2.handler;

import com.example.devify_backend.auth.oauth2.entity.AuthProvider;
import com.example.devify_backend.auth.oauth2.entity.OAuthIdentity;
import com.example.devify_backend.auth.oauth2.repository.OAuthIdentityRepository;
import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.security.JwtService;
import com.example.devify_backend.session.entity.Session;
import com.example.devify_backend.session.service.SessionService;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.http.HttpHeaders;
import org.springframework.security.web.RedirectStrategy;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuth2AuthenticationSuccessHandlerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OAuthIdentityRepository oAuthIdentityRepository;

    @Mock
    private SessionService sessionService;

    @Mock
    private JwtService jwtService;

    @Mock
    private AppProperties appProperties;

    @Mock
    private AppProperties.Oauth2 oauth2Props;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private OAuth2AuthenticationToken authenticationToken;

    @Mock
    private OAuth2User oAuth2User;

    @Mock
    private RedirectStrategy redirectStrategy;

    private OAuth2AuthenticationSuccessHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OAuth2AuthenticationSuccessHandler(
                userRepository,
                oAuthIdentityRepository,
                sessionService,
                jwtService,
                appProperties
        );
        handler.setRedirectStrategy(redirectStrategy);
    }

    @Test
    @DisplayName("onAuthenticationSuccess: Google new user - Should create user, identity, and redirect to frontend with tokens")
    void onAuthenticationSuccess_WithNewGoogleUser_ShouldCreateUserAndIdentityAndRedirect() throws Exception {
        // Arrange
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("google");
        when(authenticationToken.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("new.google@example.com");
        when(oAuth2User.getAttribute("sub")).thenReturn("google-sub-111");
        when(oAuth2User.getAttribute("name")).thenReturn("Google User");

        when(oAuthIdentityRepository.findByProviderAndProviderUserId(AuthProvider.GOOGLE, "google-sub-111"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmail("new.google@example.com")).thenReturn(Optional.empty());

        User savedUser = new User();
        savedUser.setId(10L);
        savedUser.setName("Google User");
        savedUser.setEmail("new.google@example.com");
        savedUser.setRole(Role.USER);
        savedUser.setEnabled(true);
        savedUser.setEmailVerified(true);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Session session = new Session(1L, savedUser, "refresh-token-111", LocalDateTime.now(), LocalDateTime.now().plusDays(15), false);
        when(sessionService.createSession(savedUser)).thenReturn(session);
        when(jwtService.generateToken(savedUser)).thenReturn("access-token-111");

        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        when(oauth2Props.getAuthorizedRedirectUri()).thenReturn("http://localhost:5173/oauth2/redirect");

        // Act
        handler.onAuthenticationSuccess(request, response, authenticationToken);

        // Assert
        verify(userRepository).save(any(User.class));
        verify(oAuthIdentityRepository).save(any(OAuthIdentity.class));
        
        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        
        String redirectUrl = redirectUrlCaptor.getValue();
        assertFalse(redirectUrl.contains("token="));
        assertFalse(redirectUrl.contains("refresh_token="));
        assertEquals("http://localhost:5173/oauth2/redirect", redirectUrl);

        ArgumentCaptor<String> cookieCaptor = ArgumentCaptor.forClass(String.class);
        verify(response, times(2)).addHeader(eq(HttpHeaders.SET_COOKIE), cookieCaptor.capture());
        List<String> cookies = cookieCaptor.getAllValues();
        assertTrue(cookies.stream().anyMatch(c -> c.contains("access_token=access-token-111")));
        assertTrue(cookies.stream().anyMatch(c -> c.contains("refresh_token=refresh-token-111")));
    }

    @Test
    @DisplayName("onAuthenticationSuccess: GitHub new user - Should extract ID and login, create user, link identity, and redirect")
    void onAuthenticationSuccess_WithNewGithubUser_ShouldCreateUserAndIdentityAndRedirect() throws Exception {
        // Arrange
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("github");
        when(authenticationToken.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("new.github@example.com");
        // GitHub returns id attribute as Integer
        when(oAuth2User.getAttribute("id")).thenReturn(998877);
        when(oAuth2User.getAttribute("name")).thenReturn(null);
        when(oAuth2User.getAttribute("given_name")).thenReturn(null);
        when(oAuth2User.getAttribute("login")).thenReturn("github_octocat");

        when(oAuthIdentityRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, "998877"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmail("new.github@example.com")).thenReturn(Optional.empty());

        User savedUser = new User();
        savedUser.setId(20L);
        savedUser.setName("github_octocat");
        savedUser.setEmail("new.github@example.com");
        savedUser.setRole(Role.USER);
        savedUser.setEnabled(true);
        savedUser.setEmailVerified(true);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Session session = new Session(2L, savedUser, "refresh-token-222", LocalDateTime.now(), LocalDateTime.now().plusDays(15), false);
        when(sessionService.createSession(savedUser)).thenReturn(session);
        when(jwtService.generateToken(savedUser)).thenReturn("access-token-222");

        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        when(oauth2Props.getAuthorizedRedirectUri()).thenReturn("http://localhost:5173/oauth2/redirect");

        // Act
        handler.onAuthenticationSuccess(request, response, authenticationToken);

        // Assert
        ArgumentCaptor<OAuthIdentity> identityCaptor = ArgumentCaptor.forClass(OAuthIdentity.class);
        verify(oAuthIdentityRepository).save(identityCaptor.capture());
        OAuthIdentity savedIdentity = identityCaptor.getValue();
        assertEquals(AuthProvider.GITHUB, savedIdentity.getProvider());
        assertEquals("998877", savedIdentity.getProviderUserId());

        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        String redirectUrl = redirectUrlCaptor.getValue();
        assertFalse(redirectUrl.contains("token="));
        assertFalse(redirectUrl.contains("refresh_token="));
        assertEquals("http://localhost:5173/oauth2/redirect", redirectUrl);

        ArgumentCaptor<String> cookieCaptor = ArgumentCaptor.forClass(String.class);
        verify(response, times(2)).addHeader(eq(HttpHeaders.SET_COOKIE), cookieCaptor.capture());
        List<String> cookies = cookieCaptor.getAllValues();
        assertTrue(cookies.stream().anyMatch(c -> c.contains("access_token=access-token-222")));
        assertTrue(cookies.stream().anyMatch(c -> c.contains("refresh_token=refresh-token-222")));
    }

    @Test
    @DisplayName("onAuthenticationSuccess: Returning Google User - Should bypass lookup, generate session, and redirect")
    void onAuthenticationSuccess_WithReturningUser_ShouldNotCreateUserOrIdentityAndRedirect() throws Exception {
        // Arrange
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("google");
        when(authenticationToken.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("returning@example.com");
        when(oAuth2User.getAttribute("sub")).thenReturn("google-sub-222");

        User existingUser = new User();
        existingUser.setId(30L);
        existingUser.setEmail("returning@example.com");
        existingUser.setEnabled(true);

        OAuthIdentity existingIdentity = new OAuthIdentity(1L, existingUser, AuthProvider.GOOGLE, "google-sub-222", "returning@example.com", null, null);

        when(oAuthIdentityRepository.findByProviderAndProviderUserId(AuthProvider.GOOGLE, "google-sub-222"))
                .thenReturn(Optional.of(existingIdentity));

        Session session = new Session(3L, existingUser, "refresh-token-333", LocalDateTime.now(), LocalDateTime.now().plusDays(15), false);
        when(sessionService.createSession(existingUser)).thenReturn(session);
        when(jwtService.generateToken(existingUser)).thenReturn("access-token-333");

        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        when(oauth2Props.getAuthorizedRedirectUri()).thenReturn("http://localhost:5173/oauth2/redirect");

        // Act
        handler.onAuthenticationSuccess(request, response, authenticationToken);

        // Assert
        verify(userRepository, never()).save(any(User.class));
        verify(oAuthIdentityRepository, never()).save(any(OAuthIdentity.class));
        
        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        String redirectUrl = redirectUrlCaptor.getValue();
        assertFalse(redirectUrl.contains("token="));
        assertFalse(redirectUrl.contains("refresh_token="));
        assertEquals("http://localhost:5173/oauth2/redirect", redirectUrl);

        ArgumentCaptor<String> cookieCaptor = ArgumentCaptor.forClass(String.class);
        verify(response, times(2)).addHeader(eq(HttpHeaders.SET_COOKIE), cookieCaptor.capture());
        List<String> cookies = cookieCaptor.getAllValues();
        assertTrue(cookies.stream().anyMatch(c -> c.contains("access_token=access-token-333")));
        assertTrue(cookies.stream().anyMatch(c -> c.contains("refresh_token=refresh-token-333")));
    }

    @Test
    @DisplayName("onAuthenticationSuccess: Account linking (verified local user) - Should link identity and redirect")
    void onAuthenticationSuccess_WithVerifiedLocalUser_ShouldLinkOAuthIdentityAndRedirect() throws Exception {
        // Arrange
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("github");
        when(authenticationToken.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("verified@example.com");
        when(oAuth2User.getAttribute("id")).thenReturn(443322);

        when(oAuthIdentityRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, "443322"))
                .thenReturn(Optional.empty());

        User verifiedUser = new User();
        verifiedUser.setId(40L);
        verifiedUser.setEmail("verified@example.com");
        verifiedUser.setEnabled(true);
        verifiedUser.setEmailVerified(true);
        when(userRepository.findByEmail("verified@example.com")).thenReturn(Optional.of(verifiedUser));

        Session session = new Session(4L, verifiedUser, "refresh-token-444", LocalDateTime.now(), LocalDateTime.now().plusDays(15), false);
        when(sessionService.createSession(verifiedUser)).thenReturn(session);
        when(jwtService.generateToken(verifiedUser)).thenReturn("access-token-444");

        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        when(oauth2Props.getAuthorizedRedirectUri()).thenReturn("http://localhost:5173/oauth2/redirect");

        // Act
        handler.onAuthenticationSuccess(request, response, authenticationToken);

        // Assert
        verify(userRepository, never()).save(any(User.class));
        
        ArgumentCaptor<OAuthIdentity> identityCaptor = ArgumentCaptor.forClass(OAuthIdentity.class);
        verify(oAuthIdentityRepository).save(identityCaptor.capture());
        OAuthIdentity linkedIdentity = identityCaptor.getValue();
        assertEquals(AuthProvider.GITHUB, linkedIdentity.getProvider());
        assertEquals("443322", linkedIdentity.getProviderUserId());
        assertEquals(verifiedUser, linkedIdentity.getUser());

        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        String redirectUrl = redirectUrlCaptor.getValue();
        assertFalse(redirectUrl.contains("token="));
        assertFalse(redirectUrl.contains("refresh_token="));
        assertEquals("http://localhost:5173/oauth2/redirect", redirectUrl);

        ArgumentCaptor<String> cookieCaptor = ArgumentCaptor.forClass(String.class);
        verify(response, times(2)).addHeader(eq(HttpHeaders.SET_COOKIE), cookieCaptor.capture());
        List<String> cookies = cookieCaptor.getAllValues();
        assertTrue(cookies.stream().anyMatch(c -> c.contains("access_token=access-token-444")));
        assertTrue(cookies.stream().anyMatch(c -> c.contains("refresh_token=refresh-token-444")));
    }

    @Test
    @DisplayName("onAuthenticationSuccess: Prevent takeover (unverified local user) - Should block and redirect to login page with error")
    void onAuthenticationSuccess_WithUnverifiedLocalUser_ShouldBlockLinkingAndRedirectToLoginWithError() throws Exception {
        // Arrange
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("github");
        when(authenticationToken.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("unverified@example.com");
        when(oAuth2User.getAttribute("id")).thenReturn(554433);

        when(oAuthIdentityRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, "554433"))
                .thenReturn(Optional.empty());

        User unverifiedUser = new User();
        unverifiedUser.setId(50L);
        unverifiedUser.setEmail("unverified@example.com");
        unverifiedUser.setEnabled(false); // unverified local accounts are disabled
        unverifiedUser.setEmailVerified(false);
        when(userRepository.findByEmail("unverified@example.com")).thenReturn(Optional.of(unverifiedUser));

        when(appProperties.getFrontendUrl()).thenReturn("http://localhost:5173");

        // Act
        handler.onAuthenticationSuccess(request, response, authenticationToken);

        // Assert
        verify(oAuthIdentityRepository, never()).save(any(OAuthIdentity.class));
        verify(sessionService, never()).createSession(any(User.class));
        verify(jwtService, never()).generateToken(any(User.class));

        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        String redirectUrl = redirectUrlCaptor.getValue();
        assertEquals("http://localhost:5173/login?error=Account%20linking%20not%20allowed%20for%20unverified%20local%20users.", redirectUrl);
    }

    @Test
    @DisplayName("onAuthenticationSuccess: Google disabled - Should send error redirect")
    void onAuthenticationSuccess_WithGoogleDisabled_ShouldSendErrorRedirect() throws Exception {
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("google");
        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        AppProperties.Oauth2.Provider googleProvider = new AppProperties.Oauth2.Provider();
        googleProvider.setEnabled(false);
        when(oauth2Props.getGoogle()).thenReturn(googleProvider);
        when(appProperties.getFrontendUrl()).thenReturn("http://localhost:5173");

        handler.onAuthenticationSuccess(request, response, authenticationToken);

        verify(sessionService, never()).createSession(any());
        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        assertEquals("http://localhost:5173/login?error=Google%20authentication%20is%20disabled.", redirectUrlCaptor.getValue());
    }

    @Test
    @DisplayName("onAuthenticationSuccess: GitHub disabled - Should send error redirect")
    void onAuthenticationSuccess_WithGithubDisabled_ShouldSendErrorRedirect() throws Exception {
        when(authenticationToken.getAuthorizedClientRegistrationId()).thenReturn("github");
        when(appProperties.getOauth2()).thenReturn(oauth2Props);
        AppProperties.Oauth2.Provider githubProvider = new AppProperties.Oauth2.Provider();
        githubProvider.setEnabled(false);
        when(oauth2Props.getGithub()).thenReturn(githubProvider);
        when(appProperties.getFrontendUrl()).thenReturn("http://localhost:5173");

        handler.onAuthenticationSuccess(request, response, authenticationToken);

        verify(sessionService, never()).createSession(any());
        ArgumentCaptor<String> redirectUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(redirectStrategy).sendRedirect(any(), any(), redirectUrlCaptor.capture());
        assertEquals("http://localhost:5173/login?error=GitHub%20authentication%20is%20disabled.", redirectUrlCaptor.getValue());
    }
}
