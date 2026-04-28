package com.reactivestore.config;

import com.reactivestore.model.User;
import com.reactivestore.model.UserRole;
import com.reactivestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Seeds default admin and customer users on startup if they don't exist.
 * This runs AFTER the schema.sql/data.sql scripts
 * so the users created by data.sql with dummy hashes get real BCrypt passwords.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        // Update admin password to a proper BCrypt hash
        userRepository.findByUsername("admin")
                .flatMap(admin -> {
                    admin.setPassword(passwordEncoder.encode("admin123"));
                    admin.setUpdatedAt(LocalDateTime.now());
                    return userRepository.save(admin);
                })
                .doOnSuccess(u -> log.info("✅ Admin user password initialized (username: admin, password: admin123)"))
                .subscribe();

        // Update customer password
        userRepository.findByUsername("john_doe")
                .flatMap(customer -> {
                    customer.setPassword(passwordEncoder.encode("customer123"));
                    customer.setUpdatedAt(LocalDateTime.now());
                    return userRepository.save(customer);
                })
                .doOnSuccess(u -> log.info("✅ Customer user password initialized (username: john_doe, password: customer123)"))
                .subscribe();
    }
}
