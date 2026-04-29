package com.reactivestore.controller;

import com.reactivestore.dto.ApiResponse;
import com.reactivestore.dto.ProductRequest;
import com.reactivestore.dto.ProductResponse;
import com.reactivestore.model.InventoryLog;
import com.reactivestore.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog management")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Get all products", description = "Returns all active products in the catalog")
    public Mono<ApiResponse<List<ProductResponse>>> getAllProducts() {
        log.info("Fetching all products");
        return productService.getAllProducts()
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully fetched {} products", response.getData().size()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    public Mono<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
        log.info("Fetching product details for ID: {}", id);
        return productService.getProductById(id)
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Successfully fetched product {}", id))
                .doOnError(error -> log.error("Failed to fetch product {}: {}", id, error.getMessage()));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by name")
    public Mono<ApiResponse<List<ProductResponse>>> searchProducts(@RequestParam String name) {
        log.info("Searching products with name: {}", name);
        return productService.searchProducts(name)
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Found {} products matching '{}'", response.getData().size(), name));
    }

    @GetMapping("/category/{category}")
    @Operation(summary = "Get products by category")
    public Mono<ApiResponse<List<ProductResponse>>> getProductsByCategory(@PathVariable String category) {
        log.info("Fetching products in category: {}", category);
        return productService.getProductsByCategory(category)
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Found {} products in category '{}'", response.getData().size(), category));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create a new product (Admin only)", description = "Admin only - creates a new product in the catalog")
    public Mono<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        log.info("Creating new product: {}", request.getName());
        return productService.createProduct(request)
                .map(product -> ApiResponse.success("Product created successfully", product))
                .doOnSuccess(response -> log.info("Product {} created successfully with ID {}", request.getName(), response.getData().getId()))
                .doOnError(error -> log.error("Failed to create product {}: {}", request.getName(), error.getMessage()));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update a product", description = "Admin only - updates an existing product")
    public Mono<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        log.info("Updating product {}: {}", id, request.getName());
        return productService.updateProduct(id, request)
                .map(product -> ApiResponse.success("Product updated successfully", product))
                .doOnSuccess(response -> log.info("Product {} updated successfully", id))
                .doOnError(error -> log.error("Failed to update product {}: {}", id, error.getMessage()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete a product", description = "Admin only - soft deletes a product")
    public Mono<Void> deleteProduct(@PathVariable Long id) {
        log.info("Deleting product {}", id);
        return productService.deleteProduct(id)
                .doOnSuccess(v -> log.info("Product {} deleted successfully", id))
                .doOnError(error -> log.error("Failed to delete product {}: {}", id, error.getMessage()));
    }

    @GetMapping("/low-stock")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get low stock products", description = "Admin only - returns products below stock threshold")
    public Mono<ApiResponse<List<ProductResponse>>> getLowStockProducts(
            @RequestParam(defaultValue = "10") Integer threshold) {
        log.info("Fetching low stock products with threshold: {}", threshold);
        return productService.getLowStockProducts(threshold)
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Found {} products below stock threshold {}", response.getData().size(), threshold));
    }

    @GetMapping("/{id}/inventory-log")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get inventory log", description = "Admin only - returns stock change audit trail")
    public Mono<ApiResponse<List<InventoryLog>>> getInventoryLog(@PathVariable Long id) {
        log.info("Fetching inventory log for product {}", id);
        return productService.getInventoryLog(id)
                .collectList()
                .map(ApiResponse::success)
                .doOnSuccess(response -> log.info("Fetched {} inventory log entries for product {}", response.getData().size(), id));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Upload product image")
    public Mono<ApiResponse<String>> uploadImage(@RequestPart("file") Mono<FilePart> filePartMono) {
        log.info("Uploading product image");
        return productService.uploadImage(filePartMono)
                .map(url -> ApiResponse.success("Image uploaded successfully", url))
                .doOnSuccess(response -> log.info("Product image uploaded successfully: {}", response.getData()))
                .doOnError(error -> log.error("Failed to upload product image: {}", error.getMessage()));
    }
}
