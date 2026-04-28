package com.reactivestore.repository;

import com.reactivestore.model.Product;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface ProductRepository extends R2dbcRepository<Product, Long> {

    Flux<Product> findByActiveTrue();

    Flux<Product> findByCategoryAndActiveTrue(String category);

    Flux<Product> findByNameContainingIgnoreCaseAndActiveTrue(String name);

    @Modifying
    @Query("UPDATE products SET stock = stock + :quantity WHERE id = :id AND (stock + :quantity) >= 0")
    Mono<Integer> updateStock(Long id, Integer quantity);

    @Query("SELECT stock FROM products WHERE id = :id")
    Mono<Integer> findStockById(Long id);

    Flux<Product> findByStockLessThanAndActiveTrue(Integer threshold);
}
