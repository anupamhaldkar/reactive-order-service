package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.AuthRequest;
import com.reactivestore.dto.AuthResponse;
import com.reactivestore.dto.ForgotPasswordRequest;
import com.reactivestore.dto.RegisterRequest;
import com.reactivestore.dto.ResetPasswordRequest;
import com.reactivestore.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration and login endpoints")
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user", description = "Creates a new customer account and returns a JWT token")
    public Mono<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request for username: {}", request.getUsername());
        return userService.register(request)
                .map(auth -> ApiResponse.success("Registration successful", auth))
                .doOnSuccess(response -> log.info("User {} registered successfully", request.getUsername()))
                .doOnError(error -> log.error("Registration failed for username {}: {}", request.getUsername(), error.getMessage()));
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticates user credentials and returns a JWT token")
    public Mono<ApiResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest request) {
        log.info("Login request for username: {}", request.getUsername());
        return userService.login(request)
                .map(auth -> ApiResponse.success("Login successful", auth))
                .doOnSuccess(response -> log.info("User {} logged in successfully", request.getUsername()))
                .doOnError(error -> log.error("Login failed for username {}: {}", request.getUsername(), error.getMessage()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset", description = "Sends a reset token to the user's email")
    public Mono<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Password reset request for email: {}", request.getEmail());
        return userService.forgotPassword(request)
                .doOnSuccess(v -> log.info("Password reset email sent to {}", request.getEmail()))
                .doOnError(error -> log.error("Failed to send password reset email to {}: {}", request.getEmail(), error.getMessage()))
                .then(Mono.just(ApiResponse.success("Reset email sent if account exists", null)));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password", description = "Updates password using a valid reset token")
    public Mono<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        log.info("Password reset request with token");
        return userService.resetPassword(request)
                .doOnSuccess(v -> log.info("Password reset successfully"))
                .doOnError(error -> log.error("Failed to reset password: {}", error.getMessage()))
                .then(Mono.just(ApiResponse.success("Password reset successfully", null)));
    }

    @GetMapping("/profile")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get user profile", description = "Returns the authenticated user's profile information")
    public Mono<ApiResponse<com.reactivestore.model.User>> getProfile(
            @AuthenticationPrincipal String username) {
        log.info("Fetching profile for user: {}", username);
        return userService.getUserByUsername(username)
                .map(user -> ApiResponse.success("Profile retrieved", user))
                .doOnSuccess(response -> log.info("Profile retrieved for user {}", username))
                .doOnError(error -> log.error("Failed to fetch profile for user {}: {}", username, error.getMessage()));
    }

    @PutMapping("/profile")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update user profile", description = "Updates the authenticated user's profile information")
    public Mono<ApiResponse<com.reactivestore.model.User>> updateProfile(
            @AuthenticationPrincipal String username,
            @RequestBody RegisterRequest request) {
        log.info("Updating profile for user: {}", username);
        return userService.updateProfile(username, request)
                .map(user -> ApiResponse.success("Profile updated successfully", user))
                .doOnSuccess(response -> log.info("Profile updated successfully for user {}", username))
                .doOnError(error -> log.error("Failed to update profile for user {}: {}", username, error.getMessage()));
    }
}
