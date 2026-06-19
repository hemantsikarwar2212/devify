package com.example.devify_backend.session.repository;


import java.util.Optional;
import com.example.devify_backend.session.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionRepository
    extends JpaRepository<Session, Long> {

      Optional<Session> findByRefreshToken(String refreshToken);
}