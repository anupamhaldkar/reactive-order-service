package com.reactivestore.config;

import com.reactivestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Slf4j
@Configuration
@EnableScheduling
@Profile("!test")
@RequiredArgsConstructor
public class ScheduledTasksConfig {

    private final UserRepository userRepository;

    /**
     * Clean up expired password reset tokens every hour.
     * Runs at the start of every hour.
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void cleanupExpiredResetTokens() {
        log.info("Starting cleanup of expired password reset tokens...");

        userRepository.findAll()
                .filter(user -> user.getResetToken() != null
                        && user.getResetTokenExpiry() != null
                        && user.getResetTokenExpiry().isBefore(LocalDateTime.now()))
                .flatMap(user -> {
                    user.setResetToken(null);
                    user.setResetTokenExpiry(null);
                    return userRepository.save(user);
                })
                .count()
                .doOnNext(count -> log.info("Cleaned up {} expired password reset tokens", count))
                .subscribe();
    }
}
     