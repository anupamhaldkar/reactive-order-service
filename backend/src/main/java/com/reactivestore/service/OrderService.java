package com.reactivestore.service;

import com.reactivestore.dto.*;
import com.reactivestore.exception.InvalidOrderStateException;
import com.reactivestore.exception.ResourceNotFoundException;
import com.reactivestore.model.Order;
import com.reactivestore.model.OrderItem;
import com.reactivestore.model.OrderStatus;
import com.reactivestore.repository.OrderItemRepository;
import com.reactivestore.repository.OrderRepository;
import com.reactivestore.repository.ProductRepository;
import com.reactivestore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductService productService;
    private final NotificationService notificationService;
    private final MailService mailService;
    private final TransactionalOperator transactionalOperator;

    // Valid state transitions
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
            OrderStatus.SHIPPED, Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED, Set.of(OrderStatus.REFUNDED),
            OrderStatus.CANCELLED, Set.of(),
            OrderStatus.REFUNDED, Set.of()
    );

    /**
     * Place a new order with stock validation and reservation.
     */
    public Mono<OrderResponse> placeOrder(String username, OrderRequest request) {
        Mono<OrderResponse> orderMono = userRepository.findByUsername(username)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("User", "username", username)))
                .flatMap(user -> {
                    // Create the order
                    Order order = Order.builder()
                            .userId(user.getId())
                            .status(OrderStatus.PENDING.name())
                            .shippingAddress(request.getShippingAddress())
                            .notes(request.getNotes())
                            .totalAmount(BigDecimal.ZERO)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();

                    return orderRepository.save(order)
                            .flatMap(savedOrder -> {
                                // Process each order item
                                return Flux.fromIterable(request.getItems())
                                        .flatMap(itemReq -> processOrderItem(savedOrder.getId(), itemReq))
                                        .collectList()
                                        .flatMap(items -> {
                                            // Calculate total
                                            BigDecimal total = items.stream()
                                                    .map(OrderItem::getSubtotal)
                                                    .reduce(BigDecimal.ZERO, BigDecimal::add);

                                            return orderRepository.updateTotalAmount(savedOrder.getId(), total)
                                                    .then(orderRepository.findById(savedOrder.getId()))
                                                    .flatMap(updatedOrder -> {
                                                        // Emit SSE notification
                                                        notificationService.publishOrderCreated(
                                                                updatedOrder.getId(), user.getId());

                                                        // Send order confirmation email with product details
                                                        mailService.sendOrderConfirmation(
                                                                user.getEmail(),
                                                                updatedOrder.getId(),
                                                                updatedOrder.getTotalAmount().doubleValue(),
                                                                items
                                                        ).subscribe(); // Run in background

                                                        return buildOrderResponse(updatedOrder);
                                                    });
                                        });
                            });
                });

        return orderMono.as(transactionalOperator::transactional);
    }

    /**
     * Process a single order item: validate stock, reserve it, create the item.
     */
    private Mono<OrderItem> processOrderItem(Long orderId, OrderItemRequest itemReq) {
        log.info("Processing order item: Product ID={}, Quantity={}", itemReq.getProductId(), itemReq.getQuantity());
        return productRepository.findById(itemReq.getProductId())
                .switchIfEmpty(Mono.error(
                        new ResourceNotFoundException("Product", "id", itemReq.getProductId())))
                .flatMap(product -> {
                    // Reserve stock
                    log.info("Reserving stock for product ID={}, Quantity={}", itemReq.getProductId(), itemReq.getQuantity());
                    return productService.reserveStock(product.getId(), itemReq.getQuantity())
                            .then(Mono.defer(() -> {
                                BigDecimal subtotal = product.getPrice()
                                        .multiply(BigDecimal.valueOf(itemReq.getQuantity()));

                                OrderItem orderItem = OrderItem.builder()
                                        .orderId(orderId)
                                        .productId(product.getId())
                                        .quantity(itemReq.getQuantity())
                                        .unitPrice(product.getPrice())
                                        .variant(itemReq.getVariant())
                                        .subtotal(subtotal)
                                        .createdAt(LocalDateTime.now())
                                        .build();

                                log.info("Created order item: Order ID={}, Product ID={}, Quantity={}", orderId, itemReq.getProductId(), itemReq.getQuantity());
                                return orderItemRepository.save(orderItem);
                            }));
                });
    }

    /**
     * Get an order by ID with full details.
     */
    public Mono<OrderResponse> getOrderById(Long orderId) {
        log.info("Fetching order details for ID: {}", orderId);
        return orderRepository.findById(orderId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Order", "id", orderId)))
                .flatMap(this::buildOrderResponse);
    }

    /**
     * Get all orders for a user.
     */
    public Flux<OrderResponse> getOrdersByUser(String username) {
        return userRepository.findByUsername(username)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("User", "username", username)))
                .flatMapMany(user -> orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                .flatMap(this::buildOrderResponse);
    }

    /**
     * Get all orders (Admin).
     */
    public Flux<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .flatMap(this::buildOrderResponse);
    }

    /**
     * Get orders by status (Admin).
     */
    public Flux<OrderResponse> getOrdersByStatus(String status) {
        return orderRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase())
                .flatMap(this::buildOrderResponse);
    }

    /**
     * Update order status with state machine validation.
     */
    public Mono<OrderResponse> updateOrderStatus(Long orderId, String newStatusStr) {
        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(newStatusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Mono.error(new IllegalArgumentException("Invalid order status: " + newStatusStr));
        }

        Mono<OrderResponse> statusMono = orderRepository.findById(orderId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Order", "id", orderId)))
                .flatMap(order -> {
                    OrderStatus currentStatus = OrderStatus.valueOf(order.getStatus());

                    // Validate state transition
                    Set<OrderStatus> validNextStates = VALID_TRANSITIONS.get(currentStatus);
                    if (validNextStates == null || !validNextStates.contains(newStatus)) {
                        return Mono.error(new InvalidOrderStateException(
                                currentStatus.name(), newStatus.name()));
                    }

                    String oldStatus = order.getStatus();

                    return orderRepository.updateStatus(orderId, newStatus.name())
                            .then(orderRepository.findById(orderId))
                            .flatMap(updatedOrder -> {
                                // Emit SSE notification
                                notificationService.publishStatusChange(
                                        orderId, order.getUserId(), oldStatus, newStatus.name());

                                // Send status update email
                                return userRepository.findById(order.getUserId())
                                        .flatMap(user -> mailService.sendStatusUpdate(
                                                user.getEmail(), orderId, oldStatus, newStatus.name()))
                                        .then(buildOrderResponse(updatedOrder));
                            });
                });

        return statusMono.as(transactionalOperator::transactional);
    }

    /**
     * Cancel an order and release reserved stock.
     */
    public Mono<OrderResponse> cancelOrder(Long orderId, String username) {
        Mono<OrderResponse> cancelMono = orderRepository.findById(orderId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Order", "id", orderId)))
                .flatMap(order -> {
                    // Verify ownership (unless admin)
                    return userRepository.findByUsername(username)
                            .flatMap(user -> {
                                if (!order.getUserId().equals(user.getId())
                                        && !"ADMIN".equals(user.getRole())) {
                                    return Mono.error(new IllegalArgumentException(
                                            "You are not authorized to cancel this order"));
                                }

                                OrderStatus currentStatus = OrderStatus.valueOf(order.getStatus());
                                if (!VALID_TRANSITIONS.getOrDefault(currentStatus, Set.of())
                                        .contains(OrderStatus.CANCELLED)) {
                                    return Mono.error(new InvalidOrderStateException(
                                            currentStatus.name(), "CANCELLED"));
                                }

                                // Release stock for each item
                                return orderItemRepository.findByOrderId(orderId)
                                        .flatMap(item -> productService.releaseStock(
                                                item.getProductId(), item.getQuantity()))
                                        .then(orderRepository.updateStatus(orderId, OrderStatus.CANCELLED.name()))
                                        .then(orderRepository.findById(orderId))
                                        .flatMap(updatedOrder -> {
                                            notificationService.publishOrderCancelled(
                                                    orderId, order.getUserId());
                                            return buildOrderResponse(updatedOrder);
                                        });
                            });
                });

        return cancelMono.as(transactionalOperator::transactional);
    }

    /**
     * Build a full OrderResponse with items and user details.
     */
    private Mono<OrderResponse> buildOrderResponse(Order order) {
        Mono<String> usernameMono = userRepository.findById(order.getUserId())
                .map(user -> user.getUsername())
                .defaultIfEmpty("Unknown");

        Mono<List<OrderItemResponse>> itemsMono = orderItemRepository.findByOrderId(order.getId())
                .flatMap(item -> productRepository.findById(item.getProductId())
                        .map(product -> OrderItemResponse.builder()
                                .id(item.getId())
                                .productId(item.getProductId())
                                .productName(product.getName())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .subtotal(item.getSubtotal())
                                .variant(item.getVariant())
                                .build())
                        .defaultIfEmpty(OrderItemResponse.builder()
                                .id(item.getId())
                                .productId(item.getProductId())
                                .productName("Deleted Product")
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .subtotal(item.getSubtotal())
                                .variant(item.getVariant())
                                .build()))
                .collectList();

        return Mono.zip(usernameMono, itemsMono)
                .map(tuple -> OrderResponse.builder()
                        .id(order.getId())
                        .userId(order.getUserId())
                        .username(tuple.getT1())
                        .status(order.getStatus())
                        .totalAmount(order.getTotalAmount())
                        .shippingAddress(order.getShippingAddress())
                        .notes(order.getNotes())
                        .items(tuple.getT2())
                        .createdAt(order.getCreatedAt())
                        .updatedAt(order.getUpdatedAt())
                        .build());
    }
}
