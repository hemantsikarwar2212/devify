package com.example.devify_backend.user.entity;

import com.example.devify_backend.user.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String name;

  @Column(unique = true, nullable = false)
  private String email;

  private String password;

  @Enumerated(EnumType.STRING)
  private Role role;

  @Column(nullable = false, columnDefinition = "boolean default false")
  private boolean enabled;

  @Column(nullable = false, columnDefinition = "boolean default false")
  private boolean emailVerified;

  @org.hibernate.annotations.CreationTimestamp
  @Column(nullable = false, updatable = false)
  private java.time.LocalDateTime createdAt;

  @org.hibernate.annotations.UpdateTimestamp
  @Column(nullable = false)
  private java.time.LocalDateTime updatedAt;
}