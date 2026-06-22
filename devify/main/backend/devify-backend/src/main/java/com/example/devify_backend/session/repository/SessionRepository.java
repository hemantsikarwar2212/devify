package com.example.devify_backend.session.repository;
// for session management
import java.util.List;
import com.example.devify_backend.user.entity.User;

// for optional session
import java.util.Optional;
import com.example.devify_backend.session.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionRepository
    extends JpaRepository<Session, Long> {

      Optional<Session> findByRefreshToken(String refreshToken);
      
      Optional<Session> findById(Long id);
      List<Session> findByUser(User user);
}