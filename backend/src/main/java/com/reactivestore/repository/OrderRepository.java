package com.reactivestore.repository;

import com.reactivestore.model.Order;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface OrderRepository extends R2dbcRepository<Order, Long> {

    Flux<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    Flux<Order> findByStatusOrderByCreatedAtDesc(String status);

    Flux<Order> findAllByOrderByCreatedAtDesc();

    @Modifying
    @Query("UPDATE orders SET status = :status, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    Mono<Integer> updateStatus(Long id, String status);

    @Modifying
    @Query("UPDATE orders SET total_amount = :totalAmount, updated_at = CURRENT_TIMESTAMP WHERE id = :id")
    Mono<Integer> updateTotalAmount(Long id, java.math.BigDecimal totalAmount);

    @Query("SELECT COUNT(*) FROM orders WHERE user_id = :userId AND status = :status")
    Mono<Long> countByUserIdAndStatus(Long userId, String status);
}
