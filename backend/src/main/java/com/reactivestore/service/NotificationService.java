package com.reactivestore.service;

import com.reactivestore.dto.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.LocalDateTime;

/**
 * Service for broadcasting real-time order events via Server-Sent Events (SSE).
 * Uses a Reactor Sink to create a hot publisher that all SSE subscribers listen to.
 */
@Slf4j
@Service
public class NotificationService {

    // Use multicast so only new events are sent to subscribers (no replay)
    private final Sinks.Many<OrderEvent> orderEventSink = Sinks.many().multicast().directBestEffort();

    /**
     * Get the event stream for all order events.
     */
    public Flux<OrderEvent> getOrderEvents() {
        return orderEventSink.asFlux();
    }

    /**
     * Get events filtered by a specific user.
     */
    public Flux<OrderEvent> getOrderEventsForUser(Long userId) {
        return orderEventSink.asFlux()
                .filter(event -> userId.equals(event.getUserId()));
    }

    /**
     * Publish an order created event.
     */
    public void publishOrderCreated(Long orderId, Long userId) {
        OrderEvent event = OrderEvent.builder()
                .eventType("ORDER_CREATED")
                .orderId(orderId)
                .userId(userId)
                .newStatus("PENDING")
                .message("New order #" + orderId + " has been placed")
                .timestamp(LocalDateTime.now())
                .build();

        emitEvent(event);
    }

    /**
     * Publish an order status change event.
     */
    public void publishStatusChange(Long orderId, Long userId, String oldStatus, String newStatus) {
        OrderEvent event = OrderEvent.builder()
                .eventType("STATUS_CHANGED")
                .orderId(orderId)
                .userId(userId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .message(String.format("Order #%d status changed: %s → %s", orderId, oldStatus, newStatus))
                .timestamp(LocalDateTime.now())
                .build();

        emitEvent(event);
    }

    /**
     * Publish an order cancelled event.
     */
    public void publishOrderCancelled(Long orderId, Long userId) {
        OrderEvent event = OrderEvent.builder()
                .eventType("ORDER_CANCELLED")
                .orderId(orderId)
                .userId(userId)
                .newStatus("CANCELLED")
                .message("Order #" + orderId + " has been cancelled")
                .timestamp(LocalDateTime.now())
                .build();

        emitEvent(event);
    }

    private void emitEvent(OrderEvent event) {
        Sinks.EmitResult result = orderEventSink.tryEmitNext(event);
        if (result.isFailure()) {
            log.error("Failed to emit order event: {} - Result: {}", event, result);
        } else {
            log.debug("Emitted order event: {}", event.getEventType());
        }
    }
}
