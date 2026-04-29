package com.reactivestore;

import com.reactivestore.dto.*;
import com.reactivestore.model.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
@ActiveProfiles("test")
public class OrderFlowIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void setUp() {
        // 1. Get Admin Token
        AuthRequest adminAuth = new AuthRequest("admin", "admin123");
        adminToken = loginAndGetToken(adminAuth);

        // 2. Get Customer Token
        AuthRequest customerAuth = new AuthRequest("john_doe", "customer123");
        customerToken = loginAndGetToken(customerAuth);
    }

    private String loginAndGetToken(AuthRequest authRequest) {
        return webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(authRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody(new org.springframework.core.ParameterizedTypeReference<ApiResponse<AuthResponse>>() {})
                .returnResult()
                .getResponseBody()
                .getData()
                .getToken();
    }

    @Test
    void testFullOrderFlow() {
        // 1. Admin creates a new product
        ProductRequest productReq = new ProductRequest();
        productReq.setName("Test Laptop");
        productReq.setDescription("A high-end test laptop");
        productReq.setPrice(java.math.BigDecimal.valueOf(999.99));
        productReq.setStock(50);
        productReq.setCategory("ELECTRONICS");

        ProductResponse createdProduct = webTestClient.post()
                .uri("/api/products")
                .header("Authorization", "Bearer " + adminToken)
                .bodyValue(productReq)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(new org.springframework.core.ParameterizedTypeReference<ApiResponse<ProductResponse>>() {})
                .returnResult()
                .getResponseBody()
                .getData();

        assertThat(createdProduct.getName()).isEqualTo("Test Laptop");
        Long productId = createdProduct.getId();

        // 2. Customer searches for the product
        webTestClient.get()
                .uri("/api/products/" + productId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.name").isEqualTo("Test Laptop");

        // 3. Customer places an order
        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(2);

        OrderRequest orderReq = new OrderRequest();
        orderReq.setShippingAddress("123 Test St, Test City");
        orderReq.setItems(List.of(item));

        OrderResponse placedOrder = webTestClient.post()
                .uri("/api/orders")
                .header("Authorization", "Bearer " + customerToken)
                .bodyValue(orderReq)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(new org.springframework.core.ParameterizedTypeReference<ApiResponse<OrderResponse>>() {})
                .returnResult()
                .getResponseBody()
                .getData();

        assertThat(placedOrder.getStatus()).isEqualTo(OrderStatus.PENDING.name());
        assertThat(placedOrder.getTotalAmount().doubleValue()).isEqualTo(1999.98);
        Long orderId = placedOrder.getId();

        // 4. Admin updates order status to CONFIRMED
        webTestClient.patch()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/admin/orders/" + orderId + "/status")
                        .queryParam("status", "CONFIRMED")
                        .build())
                .header("Authorization", "Bearer " + adminToken)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.status").isEqualTo("CONFIRMED");

        // 5. Customer verifies the status change
        webTestClient.get()
                .uri("/api/orders/" + orderId)
                .header("Authorization", "Bearer " + customerToken)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.data.status").isEqualTo("CONFIRMED");
    }

    @Test
    void testUnauthorizedAccess() {
        // Customer trying to create a product should fail (Forbidden)
        ProductRequest productReq = new ProductRequest();
        productReq.setName("Illegal Product");
        productReq.setPrice(java.math.BigDecimal.valueOf(10));
        productReq.setStock(1);
        productReq.setCategory("ELECTRONICS");

        webTestClient.post()
                .uri("/api/products")
                .header("Authorization", "Bearer " + customerToken)
                .bodyValue(productReq)
                .exchange()
                .expectStatus().isForbidden();
    }
}
