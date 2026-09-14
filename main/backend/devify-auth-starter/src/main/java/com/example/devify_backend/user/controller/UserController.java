package com.example.devify_backend.user.controller;

import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.service.UserService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import com.example.devify_backend.user.dto.UpdateRoleRequest;
import com.example.devify_backend.auth.dto.UpdateRoleResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;

import com.example.devify_backend.user.dto.UserResponse;


@RestController
@RequestMapping("/users")
public class UserController {

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

@PostMapping
public ResponseEntity<UserResponse> createUser(
        @Valid @RequestBody CreateUserRequest request) {

    return ResponseEntity.status(HttpStatus.CREATED).body(
            userService.createUser(request));
}

  @GetMapping("/profile")
  public String profile() {
    return "Protected Profile API";
  }
  
  @GetMapping("/me")
  public ResponseEntity<UserResponse> currentUser(Authentication authentication) {
    return ResponseEntity.ok(userService.getUserByEmail(authentication.getName()));
  }

@PreAuthorize("hasRole('ADMIN')")
@GetMapping("/admin")
public String adminOnly() {
    return "Welcome Admin";
}




 @PreAuthorize("hasRole('ADMIN')")
@PutMapping("/{id}/role")
public UpdateRoleResponse updateRole(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request){
  return userService.updateRole(id,request);
}

}