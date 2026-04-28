package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.OrderResponse;
import com.reactivestore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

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
        return orderService.getAllOrders()
                .collectList()
                .map(ApiResponse::success);
    }

    @PatchMapping("/orders/{orderId}/status")
    @Operation(summary = "Update order status (Admin only)")
    public Mono<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam String status) {
        return orderService.updateOrderStatus(orderId, status)
                .map(ApiResponse::success);
    }
}
