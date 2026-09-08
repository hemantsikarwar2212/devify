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
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Optional;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final OAuthIdentityRepository oAuthIdentityRepository;
    private final SessionService sessionService;
    private final JwtService jwtService;
    private final AppProperties appProperties;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.devify_backend.logging.AuthLogger authLogger = new com.example.devify_backend.logging.AuthLogger();

    public OAuth2AuthenticationSuccessHandler(
            UserRepository userRepository,
            OAuthIdentityRepository oAuthIdentityRepository,
            SessionService sessionService,
            JwtService jwtService,
            AppProperties appProperties) {
        this.userRepository = userRepository;
        this.oAuthIdentityRepository = oAuthIdentityRepository;
        this.sessionService = sessionService;
        this.jwtService = jwtService;
        this.appProperties = appProperties;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (response.isCommitted()) {
            return;
        }

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String registrationId = oauthToken.getAuthorizedClientRegistrationId();
        AuthProvider provider;
        try {
            provider = AuthProvider.valueOf(registrationId.toUpperCase());
        } catch (IllegalArgumentException e) {
            sendErrorRedirect(request, response, "Unsupported OAuth provider: " + registrationId);
            return;
        }

        if (appProperties != null && appProperties.getOauth2() != null) {
            if (AuthProvider.GOOGLE.equals(provider) && appProperties.getOauth2().getGoogle() != null && !appProperties.getOauth2().getGoogle().isEnabled()) {
                sendErrorRedirect(request, response, "Google authentication is disabled.");
                return;
            }
            if (AuthProvider.GITHUB.equals(provider) && appProperties.getOauth2().getGithub() != null && !appProperties.getOauth2().getGithub().isEnabled()) {
                sendErrorRedirect(request, response, "GitHub authentication is disabled.");
                return;
            }
        }

        OAuth2User oAuth2User = oauthToken.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String providerUserId = null;

        if (AuthProvider.GOOGLE.equals(provider)) {
            providerUserId = oAuth2User.getAttribute("sub");
        } else if (AuthProvider.GITHUB.equals(provider)) {
            Object idVal = oAuth2User.getAttribute("id");
            if (idVal != null) {
                providerUserId = idVal.toString();
            }
        }

        if (providerUserId == null) {
            providerUserId = oAuth2User.getName();
        }

        if (email == null) {
            sendErrorRedirect(request, response, "Email not provided by OAuth provider.");
            return;
        }

        // 1. Check if OAuthIdentity already exists
        Optional<OAuthIdentity> existingIdentity = oAuthIdentityRepository
                .findByProviderAndProviderUserId(provider, providerUserId);

        User user;
        if (existingIdentity.isPresent()) {
            user = existingIdentity.get().getUser();
        } else {
            // 2. Check if a local user with the same email already exists
            Optional<User> localUser = userRepository.findByEmail(email);
            if (localUser.isPresent()) {
                user = localUser.get();
                // Account-linking policy: block linking if the local account is not verified/enabled
                if (!user.isEmailVerified() || !user.isEnabled()) {
                    sendErrorRedirect(request, response, "Account linking not allowed for unverified local users.");
                    return;
                }
                // If verified, link account
                OAuthIdentity newIdentity = OAuthIdentity.builder()
                        .user(user)
                        .provider(provider)
                        .providerUserId(providerUserId)
                        .email(email)
                        .build();
                oAuthIdentityRepository.save(newIdentity);
            } else {
                // 3. First-time login: provision new user and link account
                String name = oAuth2User.getAttribute("name");
                if (name == null) {
                    name = oAuth2User.getAttribute("given_name");
                }
                if (name == null) {
                    name = oAuth2User.getAttribute("login"); // GitHub username fallback
                }
                if (name == null) {
                    name = email.split("@")[0];
                }

                User newUser = new User();
                newUser.setName(name);
                newUser.setEmail(email);
                newUser.setPassword(""); // empty password since authenticated via OAuth
                newUser.setRole(Role.USER);
                newUser.setEnabled(true);
                newUser.setEmailVerified(true);
                user = userRepository.save(newUser);

                OAuthIdentity newIdentity = OAuthIdentity.builder()
                        .user(user)
                        .provider(provider)
                        .providerUserId(providerUserId)
                        .email(email)
                        .build();
                oAuthIdentityRepository.save(newIdentity);
            }
        }

        // 4. Generate Devify access token and refresh session
        Session session = sessionService.createSession(user);
        String accessToken = jwtService.generateToken(user);
        authLogger.loginSuccess(email, provider.name(), request.getRemoteAddr());

        // 4.5. Set cookies for transient handoff
        boolean isSecure = request.isSecure();

        ResponseCookie accessCookie = ResponseCookie.from("access_token", accessToken)
                .secure(isSecure)
                .httpOnly(false)
                .path("/")
                .maxAge(60) // valid for 1 minute
                .sameSite("Lax")
                .build();

        ResponseCookie refreshCookie = ResponseCookie.from("refresh_token", session.getRefreshToken())
                .secure(isSecure)
                .httpOnly(false)
                .path("/")
                .maxAge(60) // valid for 1 minute
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());

        // 5. Redirect cleanly to frontend with no query parameters
        String targetUrl = UriComponentsBuilder.fromUriString(appProperties.getOauth2().getAuthorizedRedirectUri())
                .build().encode().toUriString();

        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    private void sendErrorRedirect(HttpServletRequest request, HttpServletResponse response, String errorMessage)
            throws IOException {
        String targetUrl = UriComponentsBuilder.fromUriString(appProperties.getFrontendUrl() + "/login")
                .queryParam("error", errorMessage)
                .build().encode().toUriString();
        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
