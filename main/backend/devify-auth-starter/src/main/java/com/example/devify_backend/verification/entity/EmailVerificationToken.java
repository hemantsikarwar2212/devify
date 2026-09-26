package com.example.devify_backend.verification.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import com.example.devify_backend.user.entity.User;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "email_verification_tokens", indexes = {
    @Index(name = "idx_email_verification_tokens_user_id", columnList = "user_id"),
    @Index(name = "idx_email_verification_tokens_expires_at", columnList = "expires_at")
})
public class EmailVerificationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 64, nullable = false, unique = true)
    private String token;

    @Column(length = 64, nullable = true)
    private String otp;

    @Builder.Default
    @Column(nullable = false)
    private int otpAttempts = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = true)
    private LocalDateTime verifiedAt;

    @Builder.Default
    @Column(nullable = false)
    private boolean revoked = false;

    private LocalDateTime revokedAt;

    @Transient
    private String rawOtp;
}