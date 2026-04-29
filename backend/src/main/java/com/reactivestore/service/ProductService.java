package com.reactivestore.service;

import com.reactivestore.dto.ProductRequest;
import com.reactivestore.dto.ProductResponse;
import com.reactivestore.exception.InsufficientStockException;
import com.reactivestore.exception.ResourceNotFoundException;
import com.reactivestore.model.InventoryLog;
import com.reactivestore.model.Product;
import com.reactivestore.repository.InventoryLogRepository;
import com.reactivestore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final TransactionalOperator transactionalOperator;

    /**
     * Get all active products.
     */
    public Flux<ProductResponse> getAllProducts() {
        return productRepository.findByActiveTrue()
                .map(this::toResponse);
    }

    /**
     * Get a product by ID.
     */
    public Mono<ProductResponse> getProductById(Long id) {
        return productRepository.findById(id)
                .filter(Product::getActive)
                .map(this::toResponse)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Product", "id", id)));
    }

    /**
     * Search products by name.
     */
    public Flux<ProductResponse> searchProducts(String name) {
        return productRepository.findByNameContainingIgnoreCaseAndActiveTrue(name)
                .map(this::toResponse);
    }

    /**
     * Get products by category.
     */
    public Flux<ProductResponse> getProductsByCategory(String category) {
        return productRepository.findByCategoryAndActiveTrue(category.toUpperCase())
                .map(this::toResponse);
    }

    /**
     * Get products with low stock (below threshold).
     */
    public Flux<ProductResponse> getLowStockProducts(Integer threshold) {
        return productRepository.findByStockLessThanAndActiveTrue(threshold)
                .map(this::toResponse);
    }

    /**
     * Create a new product (Admin only).
     */
    public Mono<ProductResponse> createProduct(ProductRequest request) {
        return Mono.defer(() -> {
            Product product = Product.builder()
                    .name(request.getName())
                    .description(request.getDescription())
                    .price(request.getPrice())
                    .stock(request.getStock())
                    .category(request.getCategory() != null ? request.getCategory().toUpperCase() : null)
                    .imageUrl(request.getImageUrl())
                    .variants(request.getVariants())
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            return productRepository.save(product)
                    .doOnSuccess(p -> log.info("Created product: {} (ID: {})", p.getName(), p.getId()))
                    .flatMap(savedProduct -> {
                        InventoryLog inventoryLog = InventoryLog.builder()
                                .productId(savedProduct.getId())
                                .changeQty(savedProduct.getStock())
                                .reason("Initial stock on product creation")
                                .createdAt(LocalDateTime.now())
                                .build();
                        return inventoryLogRepository.save(inventoryLog)
                                .thenReturn(savedProduct);
                    })
                    .map(this::toResponse);
        }).as(transactionalOperator::transactional);
    }

    /**
     * Update an existing product (Admin only).
     */
    public Mono<ProductResponse> updateProduct(Long id, ProductRequest request) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Product", "id", id)))
                .flatMap(existing -> {
                    int stockDiff = request.getStock() - existing.getStock();
                    existing.setName(request.getName());
                    existing.setDescription(request.getDescription());
                    existing.setPrice(request.getPrice());
                    existing.setStock(request.getStock());
                    existing.setCategory(request.getCategory() != null
                            ? request.getCategory().toUpperCase() : existing.getCategory());
                    existing.setImageUrl(request.getImageUrl());
                    existing.setVariants(request.getVariants());
                    existing.setUpdatedAt(LocalDateTime.now());

                    return productRepository.save(existing)
                            .flatMap(updated -> {
                                if (stockDiff != 0) {
                                    InventoryLog inventoryLog = InventoryLog.builder()
                                            .productId(updated.getId())
                                            .changeQty(stockDiff)
                                            .reason("Manual stock adjustment via product update")
                                            .createdAt(LocalDateTime.now())
                                            .build();
                                    return inventoryLogRepository.save(inventoryLog)
                                            .thenReturn(updated);
                                }
                                return Mono.just(updated);
                            });
                })
                .doOnSuccess(p -> log.info("Updated product: {} (ID: {})", p.getName(), p.getId()))
                .map(this::toResponse)
                .as(transactionalOperator::transactional);
    }

    /**
     * Soft-delete a product (Admin only).
     */
    public Mono<Void> deleteProduct(Long id) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Product", "id", id)))
                .flatMap(product -> {
                    product.setActive(false);
                    product.setUpdatedAt(LocalDateTime.now());
                    return productRepository.save(product);
                })
                .doOnSuccess(p -> log.info("Soft-deleted product ID: {}", id))
                .then()
                .as(transactionalOperator::transactional);
    }

    /**
     * Reserve stock for an order (decrease stock).
     */
    public Mono<Void> reserveStock(Long productId, int quantity) {
        return productRepository.findById(productId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Product", "id", productId)))
                .flatMap(product -> {
                    if (product.getStock() < quantity) {
                        return Mono.error(new InsufficientStockException(
                                productId, quantity, product.getStock()));
                    }
                    return productRepository.updateStock(productId, -quantity)
                            .flatMap(rowsUpdated -> {
                                if (rowsUpdated == 0) {
                                    return Mono.error(new InsufficientStockException(
                                            productId, quantity, product.getStock()));
                                }
                                InventoryLog inventoryLog = InventoryLog.builder()
                                        .productId(productId)
                                        .changeQty(-quantity)
                                        .reason("Stock reserved for order")
                                        .createdAt(LocalDateTime.now())
                                        .build();
                                return inventoryLogRepository.save(inventoryLog).then();
                            });
                })
                .as(transactionalOperator::transactional);
    }

    /**
     * Release stock (on order cancellation).
     */
    public Mono<Void> releaseStock(Long productId, int quantity) {
        return productRepository.updateStock(productId, quantity)
                .flatMap(rowsUpdated -> {
                    InventoryLog inventoryLog = InventoryLog.builder()
                            .productId(productId)
                            .changeQty(quantity)
                            .reason("Stock released due to order cancellation")
                            .createdAt(LocalDateTime.now())
                            .build();
                    return inventoryLogRepository.save(inventoryLog).then();
                })
                .as(transactionalOperator::transactional);
    }

    /**
     * Get inventory audit log for a product.
     */
    public Flux<InventoryLog> getInventoryLog(Long productId) {
        return inventoryLogRepository.findByProductIdOrderByCreatedAtDesc(productId);
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .category(product.getCategory())
                .imageUrl(product.getImageUrl())
                .variants(product.getVariants())
                .active(product.getActive())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    public Mono<String> uploadImage(Mono<FilePart> filePartMono) {
        return filePartMono.flatMap(filePart -> {
            String fileName = UUID.randomUUID() + "-" + filePart.filename();
            Path uploadPath = Paths.get("uploads").toAbsolutePath();
            
            try {
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                
                Path filePath = uploadPath.resolve(fileName);
                return filePart.transferTo(filePath)
                        .then(Mono.just("/uploads/" + fileName));
            } catch (IOException e) {
                return Mono.error(new RuntimeException("Failed to create upload directory", e));
            }
        });
    }
}
