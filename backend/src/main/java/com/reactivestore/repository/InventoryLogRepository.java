package com.reactivestore.repository;

import com.reactivestore.model.InventoryLog;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface InventoryLogRepository extends R2dbcRepository<InventoryLog, Long> {

    Flux<InventoryLog> findByProductIdOrderByCreatedAtDesc(Long productId);
}
