package com.reactivestore.service;

import com.reactivestore.dto.AuthRequest;
import com.reactivestore.dto.AuthResponse;
import com.reactivestore.dto.ForgotPasswordRequest;
import com.reactivestore.dto.RegisterRequest;
import com.reactivestore.dto.ResetPasswordRequest;
import com.reactivestore.exception.DuplicateResourceException;
import com.reactivestore.exception.ResourceNotFoundException;
import com.reactivestore.model.User;
import com.reactivestore.model.UserRole;
import com.reactivestore.repository.UserRepository;
import com.reactivestore.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailService mailService;

    /**
     * Register a new user.
     */
    public Mono<AuthResponse> register(RegisterRequest request) {
        return userRepository.existsByUsername(request.getUsername())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new DuplicateResourceException(
                                "User", "username", request.getUsername()));
                    }
                    return userRepository.existsByEmail(request.getEmail());
                })
                .flatMap(emailExists -> {
                    if (emailExists) {
                        return Mono.error(new DuplicateResourceException(
                                "User", "email", request.getEmail()));
                    }

                    User user = User.builder()
                            .username(request.getUsername())
                            .password(passwordEncoder.encode(request.getPassword()))
                            .email(request.getEmail())
                            .fullName(request.getFullName())
                            .role(UserRole.CUSTOMER.name())
                            .active(true)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();

                    return userRepository.save(user);
                })
                .map(savedUser -> {
                    String token = jwtService.generateToken(
                            savedUser.getUsername(), savedUser.getRole());

                    log.info("User registered: {} (ID: {})", savedUser.getUsername(), savedUser.getId());

                    return AuthResponse.builder()
                            .token(token)
                            .username(savedUser.getUsername())
                            .role(savedUser.getRole())
                            .expiresIn(jwtService.getExpiration())
                            .build();
                });
    }

    /**
     * Authenticate a user and return JWT token.
     */
    public Mono<AuthResponse> login(AuthRequest request) {
        return userRepository.findByUsername(request.getUsername())
                .switchIfEmpty(Mono.error(new BadCredentialsException("Invalid credentials")))
                .flatMap(user -> {
                    if (!user.getActive()) {
                        return Mono.error(new BadCredentialsException("Account is deactivated"));
                    }

                    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                        return Mono.error(new BadCredentialsException("Invalid credentials"));
                    }

                    String token = jwtService.generateToken(user.getUsername(), user.getRole());

                    log.info("User logged in: {}", user.getUsername());

                    return Mono.just(AuthResponse.builder()
                            .token(token)
                            .username(user.getUsername())
                            .role(user.getRole())
                            .expiresIn(jwtService.getExpiration())
                            .build());
                });
    }

    /**
     * Get user profile by username.
     */
    public Mono<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("User", "username", username)));
    }

    /**
     * Generate reset token and send email.
     */
    public Mono<Void> forgotPassword(ForgotPasswordRequest request) {
        return userRepository.findByEmail(request.getEmail())
                .flatMap(user -> {
                    String token = java.util.UUID.randomUUID().toString();
                    user.setResetToken(token);
                    user.setResetTokenExpiry(LocalDateTime.now().plusHours(1));
                    
                    return userRepository.save(user)
                            .flatMap(savedUser -> mailService.sendPasswordResetEmail(savedUser.getEmail(), token));
                })
                // Silently succeed even if email doesn't exist for security
                .onErrorResume(e -> Mono.empty())
                .then();
    }

    /**
     * Verify token and update password.
     */
    public Mono<Void> resetPassword(ResetPasswordRequest request) {
        return userRepository.findByResetToken(request.getToken())
                .switchIfEmpty(Mono.error(new BadCredentialsException("Invalid or expired reset token")))
                .flatMap(user -> {
                    if (user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
                        return Mono.error(new BadCredentialsException("Reset token has expired"));
                    }

                    user.setPassword(passwordEncoder.encode(request.getNewPassword()));
                    user.setResetToken(null);
                    user.setResetTokenExpiry(null);
                    user.setUpdatedAt(LocalDateTime.now());

                    return userRepository.save(user).then();
                });
    }

    /**
     * Update user profile information.
     */
    public Mono<User> updateProfile(String username, RegisterRequest request) {
        return userRepository.findByUsername(username)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("User", "username", username)))
                .flatMap(user -> {
                    // Check if email is being changed and if it's already taken
                    if (!user.getEmail().equals(request.getEmail())) {
                        return userRepository.existsByEmail(request.getEmail())
                                .flatMap(emailExists -> {
                                    if (emailExists) {
                                        return Mono.error(new DuplicateResourceException(
                                                "User", "email", request.getEmail()));
                                    }
                                    return updateUserFields(user, request);
                                });
                    }
                    return updateUserFields(user, request);
                });
    }

    private Mono<User> updateUserFields(User user, RegisterRequest request) {
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }
}
