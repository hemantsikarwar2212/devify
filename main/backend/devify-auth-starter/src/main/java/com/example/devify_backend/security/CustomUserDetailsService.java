package com.example.devify_backend.security;

import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.repository.UserRepository;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;



import java.util.List;

@Service
public class CustomUserDetailsService
    implements UserDetailsService {

  private final UserRepository userRepository;

  public CustomUserDetailsService(
      UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Override
  public UserDetails loadUserByUsername(String email)
      throws UsernameNotFoundException {

    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UsernameNotFoundException("User not found"));

    return new org.springframework.security.core.userdetails.User(
        user.getEmail(),
        user.getPassword(),
        user.isEnabled(),
        true,
        true,
        true,
        List.of(
            new SimpleGrantedAuthority(
                SecurityConstants.ROLE_PREFIX + user.getRole().name())));

  }
}