package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.OrderRequest;
import com.reactivestore.dto.OrderResponse;
import com.reactivestore.service.OrderService;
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

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Orders", description = "Order management endpoints")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place a new order",
            description = "Creates a new order with stock validation and reservation")
    public Mono<ApiResponse<OrderResponse>> placeOrder(
            @AuthenticationPrincipal String username,
            @Valid @RequestBody OrderRequest request) {
        log.info("Placing order for user {} with {} items", username, request.getItems().size());
        return orderService.placeOrder(username, request)
                .map(order -> ApiResponse.success("Order placed successfully", order))
                .doOnSuccess(response -> log.info("Order {} placed successfully for user {}", response.getData().getId(), username))
                .doOnError(error -> log.error("Failed to place order for user {}: {}", username, error.getMessage()));
    }

    @GetMapping("/my-orders")
    @Operation(summary = "Get my orders", description = "Returns all orders for the authenticated user")
    public Mono<ApiResponse<List<OrderResponse>>> getMyOrders(
            @AuthenticationPrincipal String username) {
        log.info("Fetching orders for user: {}", username);
        return orderService.getOrdersByUser(username)
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully fetched {} orders for user {}", response.getData().size(), username));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID")
    public Mono<ApiResponse<OrderResponse>> getOrderById(@PathVariable Long id) {
        log.info("Fetching order details for ID: {}", id);
        return orderService.getOrderById(id)
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully fetched order {}", id))
                .doOnError(error -> log.error("Failed to fetch order {}: {}", id, error.getMessage()));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an order",
            description = "Cancels the order and releases reserved stock")
    public Mono<ApiResponse<OrderResponse>> cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal String username) {
        log.info("Cancelling order {} by user {}", id, username);
        return orderService.cancelOrder(id, username)
                .map(order -> ApiResponse.success("Order cancelled successfully", order))
                .doOnSuccess(response -> log.info("Order {} cancelled successfully by user {}", id, username))
                .doOnError(error -> log.error("Failed to cancel order {} by user {}: {}", id, username, error.getMessage()));
    }
}
