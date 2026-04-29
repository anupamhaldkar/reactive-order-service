package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.OrderResponse;
import com.reactivestore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin", description = "Administrative operations for orders and inventory")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final OrderService orderService;

    @GetMapping("/orders")
    @Operation(summary = "Get all orders (Admin only)")
    public Mono<ApiResponse<List<OrderResponse>>> getAllOrders() {
        log.info("Admin request: Fetching all orders");
        return orderService.getAllOrders()
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully fetched {} orders", response.getData().size()));
    }

    @PatchMapping("/orders/{orderId}/status")
    @Operation(summary = "Update order status (Admin only)")
    public Mono<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam String status) {
        log.info("Admin request: Updating order {} status to {}", orderId, status);
        return orderService.updateOrderStatus(orderId, status)
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully updated order {} status to {}", orderId, status))
                .doOnError(error -> log.error("Failed to update order {} status: {}", orderId, error.getMessage()));
    }
}
