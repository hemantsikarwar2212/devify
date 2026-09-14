package com.example.devify_backend.user.service;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.security.SecurityConstants;
import com.example.devify_backend.user.dto.CreateUserRequest;
import com.example.devify_backend.user.entity.User;
import com.example.devify_backend.user.enums.Role;
import com.example.devify_backend.user.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.devify_backend.exception.userException.UserAlreadyExistsException;
import com.example.devify_backend.user.dto.UpdateRoleRequest;
import com.example.devify_backend.exception.userException.UserNotFoundException;

import com.example.devify_backend.auth.dto.UpdateRoleResponse;
import com.example.devify_backend.verification.service.VerificationService;

import org.springframework.transaction.annotation.Transactional;

import com.example.devify_backend.mail.service.MailService;
import com.example.devify_backend.verification.entity.EmailVerificationToken;
import com.example.devify_backend.user.dto.UserResponse;

@Service
public class UserService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final VerificationService verificationService;
  private final MailService mailService;
  private final AppProperties appProperties;

  public UserService(UserRepository userRepository,
                     PasswordEncoder passwordEncoder,
                      VerificationService verificationService,
                      MailService mailService,
                      AppProperties appProperties
                      ) {
      this.userRepository = userRepository;
      this.passwordEncoder = passwordEncoder;
      this.verificationService = verificationService;
      this.mailService = mailService;
      this.appProperties = appProperties;
  }

  @Transactional
  public UserResponse createUser(CreateUserRequest request) {

    //Check User Exists
    if (userRepository.findByEmail(request.email).isPresent()) {
      throw new UserAlreadyExistsException(
          "Email already registered");
    }

    User user = new User();

    user.setName(request.name);
    user.setEmail(request.email);
    user.setPassword(passwordEncoder.encode(request.password));
    boolean isFirstUser = userRepository.count() == 0;
    user.setRole(isFirstUser ? Role.ADMIN : Role.USER);

    user.setEnabled(false);
    user.setEmailVerified(false);


   User savedUser = userRepository.save(user);

EmailVerificationToken verificationToken =
        verificationService.createVerificationToken(savedUser);

String verificationLink =
        appProperties.getBaseUrl() + SecurityConstants.VERIFY_EMAIL_ENDPOINT
        + verificationToken.getToken();

mailService.sendVerificationEmail(
        savedUser.getEmail(),
        verificationLink,
        verificationToken.getRawOtp());




   return new UserResponse(
        savedUser.getId(),
        savedUser.getName(),
        savedUser.getEmail(),
        savedUser.getRole(),
        savedUser.isEnabled(),
        savedUser.isEmailVerified()
);
  }

  

  //Updating the Role of the user
  @Transactional
  public UpdateRoleResponse updateRole(Long userId,UpdateRoleRequest request){
          User user = userRepository.findById(userId).orElseThrow(
            () -> new UserNotFoundException("User Not Found")
          );  
  user.setRole(request.getRole());
  User savedUser = userRepository.save(user);
  return new UpdateRoleResponse("Role updated successfully",savedUser.getRole());
    }

  @Transactional(readOnly = true)
  public UserResponse getUserByEmail(String email) {
    User user = userRepository.findByEmail(email).orElseThrow(
        () -> new UserNotFoundException("User Not Found")
    );
    return new UserResponse(
        user.getId(),
        user.getName(),
        user.getEmail(),
        user.getRole(),
        user.isEnabled(),
        user.isEmailVerified()
    );
  }
}