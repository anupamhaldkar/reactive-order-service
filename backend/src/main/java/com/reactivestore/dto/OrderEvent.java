package com.reactivestore.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for Server-Sent Events (SSE) notifications.
 * Used to push real-time order status updates to connected clients.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderEvent {
    private String eventType;   // ORDER_CREATED, ORDER_UPDATED, STATUS_CHANGED
    private Long orderId;
    private Long userId;
    private String oldStatus;
    private String newStatus;
    private String message;
    private LocalDateTime timestamp;
}
