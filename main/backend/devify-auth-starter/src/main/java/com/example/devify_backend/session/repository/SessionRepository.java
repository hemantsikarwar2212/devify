package com.example.devify_backend.session.repository;
// for session management
import java.util.List;
import com.example.devify_backend.user.entity.User;

// for optional session
import java.util.Optional;
import com.example.devify_backend.session.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SessionRepository
    extends JpaRepository<Session, Long> {

      Optional<Session> findByRefreshToken(String refreshToken);
      
  
      List<Session> findAllByUser(User user);

      @Modifying
      @Query("UPDATE Session s SET s.revoked = true WHERE s.user = :user AND s.revoked = false")
      int revokeAllByUser(@Param("user") User user);

      @Modifying
      @Query("DELETE FROM Session s WHERE s.expiresAt < :cutoff")
      int deleteExpiredSessions(@Param("cutoff") java.time.LocalDateTime cutoff);
}