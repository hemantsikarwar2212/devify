package com.example.devify_backend.user.service;

import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.devify_backend.exception.UserAlreadyExistsException;

@Service
public class UserService {

 private final UserRepository userRepository;
private final PasswordEncoder passwordEncoder;

public UserService(UserRepository userRepository,
                   PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
}
  public User createUser(CreateUserRequest request) {


    if (userRepository.findByEmail(request.email).isPresent()) {
      throw new UserAlreadyExistsException(
          "Email already registered");
    }
    User user = new User();

    user.setName(request.name);
    user.setEmail(request.email);
    user.setPassword(passwordEncoder.encode(request.password));
    user.setRole(Role.USER);

    return userRepository.save(user);
  }
}