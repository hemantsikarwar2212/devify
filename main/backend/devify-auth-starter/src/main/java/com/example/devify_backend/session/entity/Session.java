package com.example.devify_backend.session.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import com.example.devify_backend.user.entity.User;
import jakarta.persistence.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "sessions", indexes = {
    @Index(name = "idx_sessions_user_id", columnList = "user_id"),
    @Index(name = "idx_sessions_expires_at", columnList = "expires_at")
})
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(unique = true, nullable = false)
    private String refreshToken;

    private LocalDateTime createdAt;

    private LocalDateTime expiresAt;

    private boolean revoked;

    @Column(length = 45)
    private String ipAddress;

    @Column(length = 512)
    private String userAgent;

    @Column(length = 20)
    private String deviceType;

    public Session(Long id, User user, String refreshToken, LocalDateTime createdAt, LocalDateTime expiresAt, boolean revoked) {
        this(id, user, refreshToken, createdAt, expiresAt, revoked, null, null, null);
    }
}