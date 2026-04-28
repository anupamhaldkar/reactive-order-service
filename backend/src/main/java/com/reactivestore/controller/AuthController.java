package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.AuthRequest;
import com.reactivestore.dto.AuthResponse;
import com.reactivestore.dto.ForgotPasswordRequest;
import com.reactivestore.dto.RegisterRequest;
import com.reactivestore.dto.ResetPasswordRequest;
import com.reactivestore.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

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
        return userService.register(request)
                .map(auth -> ApiResponse.success("Registration successful", auth));
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticates user credentials and returns a JWT token")
    public Mono<ApiResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest request) {
        return userService.login(request)
                .map(auth -> ApiResponse.success("Login successful", auth));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset", description = "Sends a reset token to the user's email")
    public Mono<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return userService.forgotPassword(request)
                .then(Mono.just(ApiResponse.success("Reset email sent if account exists", null)));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password", description = "Updates password using a valid reset token")
    public Mono<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return userService.resetPassword(request)
                .then(Mono.just(ApiResponse.success("Password reset successfully", null)));
    }
}
