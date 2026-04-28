package com.reactivestore.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Reactive Order Management API",
                version = "1.0.0",
                description = """
                        A fully reactive e-commerce order management backend built with
                        Spring WebFlux, R2DBC, and JWT authentication.
                        
                        ## Features
                        - **Product Catalog**: CRUD operations with search and category filtering
                        - **Order Management**: Place, track, cancel orders with state machine validation
                        - **Inventory**: Automatic stock reservation/release with audit logging
                        - **Real-time Notifications**: SSE-based live order status updates
                        - **Security**: JWT-based authentication with role-based access control
                        """,
                contact = @Contact(
                        name = "Reactive Store Team",
                        email = "api@reactivestore.com"
                ),
                license = @License(
                        name = "MIT License",
                        url = "https://opensource.org/licenses/MIT"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Local Development")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "JWT Authentication. Get a token from /api/auth/login"
)
public class OpenApiConfig {
}
