package com.reactivestore.controller;

import com.reactivestore.dto.OrderEvent;
import com.reactivestore.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Server-Sent Events (SSE) controller for real-time order notifications.
 * Clients can subscribe to this endpoint to receive live order updates.
 */
@Slf4j
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Notifications", description = "Real-time SSE notification endpoints")
public class NotificationController {

    private final NotificationService notificationService;
    private final com.reactivestore.repository.UserRepository userRepository;

    @GetMapping(value = "/orders", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to order events",
            description = "SSE stream of relevant order events. Admins see all events, customers see only their own.")
    public Flux<OrderEvent> streamOrderEvents() {
        return org.springframework.security.core.context.ReactiveSecurityContextHolder.getContext()
                .map(org.springframework.security.core.context.SecurityContext::getAuthentication)
                .flatMapMany(auth -> {
                    String username = auth.getName();
                    boolean isAdmin = auth.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

                    if (isAdmin) {
                        log.info("Admin {} connected to all order events", username);
                        return notificationService.getOrderEvents();
                    } else {
                        return userRepository.findByUsername(username)
                                .flatMapMany(user -> {
                                    log.info("Customer {} connected to their own order events", username);
                                    return notificationService.getOrderEventsForUser(user.getId());
                                });
                    }
                });
    }
}
