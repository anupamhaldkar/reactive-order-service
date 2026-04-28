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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog management")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Get all products", description = "Returns all active products in the catalog")
    public Mono<ApiResponse<List<ProductResponse>>> getAllProducts() {
        return productService.getAllProducts()
                .collectList()
                .map(ApiResponse::success);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    public Mono<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
        return productService.getProductById(id)
                .map(ApiResponse::success);
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by name")
    public Mono<ApiResponse<List<ProductResponse>>> searchProducts(@RequestParam String name) {
        return productService.searchProducts(name)
                .collectList()
                .map(ApiResponse::success);
    }

    @GetMapping("/category/{category}")
    @Operation(summary = "Get products by category")
    public Mono<ApiResponse<List<ProductResponse>>> getProductsByCategory(@PathVariable String category) {
        return productService.getProductsByCategory(category)
                .collectList()
                .map(ApiResponse::success);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create a new product (Admin only)", description = "Admin only - creates a new product in the catalog")
    public Mono<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.createProduct(request)
                .map(product -> ApiResponse.success("Product created successfully", product));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update a product", description = "Admin only - updates an existing product")
    public Mono<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(id, request)
                .map(product -> ApiResponse.success("Product updated successfully", product));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete a product", description = "Admin only - soft deletes a product")
    public Mono<Void> deleteProduct(@PathVariable Long id) {
        return productService.deleteProduct(id);
    }

    @GetMapping("/low-stock")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get low stock products", description = "Admin only - returns products below stock threshold")
    public Mono<ApiResponse<List<ProductResponse>>> getLowStockProducts(
            @RequestParam(defaultValue = "10") Integer threshold) {
        return productService.getLowStockProducts(threshold)
                .collectList()
                .map(ApiResponse::success);
    }

    @GetMapping("/{id}/inventory-log")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get inventory log", description = "Admin only - returns stock change audit trail")
    public Mono<ApiResponse<List<InventoryLog>>> getInventoryLog(@PathVariable Long id) {
        return productService.getInventoryLog(id)
                .collectList()
                .map(ApiResponse::success);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Upload product image")
    public Mono<ApiResponse<String>> uploadImage(@RequestPart("file") Mono<FilePart> filePartMono) {
        return productService.uploadImage(filePartMono)
                .map(url -> ApiResponse.success("Image uploaded successfully", url));
    }
}
