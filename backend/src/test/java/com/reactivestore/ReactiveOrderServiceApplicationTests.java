package com.reactivestore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class ReactiveOrderServiceApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void contextLoads() {
    }

    @Test
    void healthEndpoint_returnsUp() {
        webTestClient.get()
                .uri("/actuator/health")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void getProducts_withoutAuth_returnsOk() {
        webTestClient.get()
                .uri("/api/products")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data").isArray()
                .jsonPath("$.data.length()").isEqualTo(10);
    }

    @Test
    void getProductById_existingProduct_returnsProduct() {
        webTestClient.get()
                .uri("/api/products/1")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data.name").isEqualTo("MacBook Pro 16\"");
    }

    @Test
    void searchProducts_byName_returnsResults() {
        webTestClient.get()
                .uri("/api/products/search?name=MacBook")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data").isArray();
    }

    @Test
    void getProductsByCategory_electronics_returnsFiltered() {
        webTestClient.get()
                .uri("/api/products/category/ELECTRONICS")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data").isArray();
    }

    @Test
    void registerUser_validData_returnsToken() {
        String registerBody = """
                {
                    "username": "testuser",
                    "password": "test123456",
                    "email": "test@example.com",
                    "fullName": "Test User"
                }
                """;

        webTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(registerBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data.token").isNotEmpty()
                .jsonPath("$.data.username").isEqualTo("testuser")
                .jsonPath("$.data.role").isEqualTo("CUSTOMER");
    }

    @Test
    void loginUser_validCredentials_returnsToken() {
        String loginBody = """
                {
                    "username": "admin",
                    "password": "admin123"
                }
                """;

        webTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginBody)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.data.token").isNotEmpty();
    }

    @Test
    void placeOrder_withoutAuth_returnsUnauthorized() {
        String orderBody = """
                {
                    "items": [
                        {"productId": 1, "quantity": 1}
                    ],
                    "shippingAddress": "123 Main St"
                }
                """;

        webTestClient.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(orderBody)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void adminEndpoint_withoutAuth_returnsUnauthorized() {
        webTestClient.get()
                .uri("/api/admin/orders")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void swaggerUi_isAccessible() {
        webTestClient.get()
                .uri("/swagger-ui.html")
                .exchange()
                .expectStatus().is3xxRedirection();
    }
}
