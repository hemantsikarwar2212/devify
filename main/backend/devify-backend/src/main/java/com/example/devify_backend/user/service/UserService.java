package com.example.devify_backend.user.service;

import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.devify_backend.exception.UserAlreadyExistsException;
import com.example.devify_backend.user.dto.UpdateRoleRequest;
import com.example.devify_backend.exception.UserNotFoundException;

import com.example.devify_backend.auth.dto.UpdateRoleResponse;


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

    //Check User Exists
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

  
  public UpdateRoleResponse updateRole(Long userId,UpdateRoleRequest request){
          User user = userRepository.findById(userId).orElseThrow(
            () -> new UserNotFoundException("User Not Found")
          );  
user.setRole(request.getRole());
User savedUser = userRepository.save(user);
return new UpdateRoleResponse("Role updated successfully",savedUser.getRole());
  }
}