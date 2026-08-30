package com.example.devify_backend.auth.oauth2.repository;

import com.example.devify_backend.auth.oauth2.entity.AuthProvider;
import com.example.devify_backend.auth.oauth2.entity.OAuthIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface OAuthIdentityRepository extends JpaRepository<OAuthIdentity, Long> {

    Optional<OAuthIdentity> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    List<OAuthIdentity> findAllByUserId(Long userId);
}
