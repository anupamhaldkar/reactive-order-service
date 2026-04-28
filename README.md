# 🚀 Reactive Order Management Service

A production-ready, **fully reactive** e-commerce order management backend built with **Java 21**, **Spring WebFlux**, **R2DBC**, and **JWT authentication**. Designed for high concurrency and non-blocking I/O from HTTP layer to database.

---

## 📑 Table of Contents

- [Architecture Overview](#-architecture-overview)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Default Users](#-default-users)
- [API Reference](#-api-reference)
  - [Authentication](#1-authentication)
  - [Products](#2-products)
  - [Orders](#3-orders)
  - [Admin](#4-admin)
  - [Notifications (SSE)](#5-notifications-sse)
  - [Actuator](#6-actuator)
- [Order State Machine](#-order-state-machine)
- [Database Schema](#-database-schema)
- [Security Model](#-security-model)
- [Docker](#-docker)
- [Configuration](#-configuration)

---

## 🏗 Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                     Client (cURL / Postman / UI)        │
└────────────────────────┬────────────────────────────────┘
                         │  HTTP / SSE
┌────────────────────────▼────────────────────────────────┐
│              Spring WebFlux (Netty)                      │
│  ┌──────────┐ ┌──────────┐ ┌───────┐ ┌──────────────┐  │
│  │   Auth   │ │ Product  │ │ Order │ │ Notification │  │
│  │Controller│ │Controller│ │Contrl.│ │  Controller  │  │
│  └────┬─────┘ └────┬─────┘ └───┬───┘ └──────┬───────┘  │
│       │             │           │             │          │
│  ┌────▼─────┐ ┌────▼──────┐ ┌──▼──────┐ ┌───▼────────┐ │
│  │  User    │ │  Product  │ │  Order  │ │Notification│ │
│  │ Service  │ │  Service  │ │ Service │ │  Service   │ │
│  └────┬─────┘ └────┬──────┘ └──┬──────┘ └────────────┘ │
│       │             │           │                        │
│  ┌────▼─────────────▼───────────▼──────────────────────┐ │
│  │           R2DBC Reactive Repositories               │ │
│  └─────────────────────┬───────────────────────────────┘ │
└────────────────────────┼────────────────────────────────┘
                         │
              ┌──────────▼──────────┐
              │  PostgreSQL (Docker) │
              └─────────────────────┘
```

**Key design principles:**
- **Fully non-blocking** — Mono/Flux from controller to database via R2DBC
- **State machine** — Order lifecycle governed by validated transitions
- **Inventory management** — Stock reservation on order, release on cancel, with audit trail
- **Real-time updates** — Server-Sent Events (SSE) for order lifecycle notifications
- **JWT security** — Stateless authentication with role-based access control

---

## 🛠 Tech Stack

| Layer          | Technology                          |
|----------------|-------------------------------------|
| Language       | Java 21                             |
| Framework      | Spring Boot 3.3.5 + Spring WebFlux  |
| Database       | PostgreSQL 16 (Docker)              |
| DB Access      | Spring Data R2DBC (reactive)        |
| Authentication | JWT (jjwt 0.12.6) + Spring Security |
| API Docs       | SpringDoc OpenAPI (Swagger UI)      |
| Build          | Maven                               |
| Containerization | Docker (multi-stage build)        |
| Monitoring     | Spring Actuator                     |
| Utilities      | Lombok                              |

---

## 📂 Project Structure

```
src/main/java/com/reactivestore/
├── ReactiveOrderServiceApplication.java    # Entry point
├── config/
│   ├── DataInitializer.java                # Seeds default users on startup
│   ├── OpenApiConfig.java                  # Swagger/OpenAPI configuration
│   ├── R2dbcConfig.java                    # R2DBC connection pool setup
│   ├── SecurityConfig.java                 # WebFlux security filter chain
│   └── WebFluxConfig.java                  # WebFlux CORS & config
├── controller/
│   ├── AuthController.java                 # POST /api/auth/register, /login
│   ├── ProductController.java              # CRUD + search + inventory log
│   ├── OrderController.java                # Place, view, cancel orders
│   ├── AdminController.java                # Admin order management
│   └── NotificationController.java         # SSE order event stream
├── dto/
│   ├── ApiResponse.java                    # Unified response wrapper
│   ├── AuthRequest.java / AuthResponse.java
│   ├── RegisterRequest.java
│   ├── OrderRequest.java / OrderResponse.java
│   ├── OrderItemRequest.java / OrderItemResponse.java
│   ├── OrderEvent.java                     # SSE event payload
│   └── ProductRequest.java / ProductResponse.java
├── exception/
│   ├── GlobalExceptionHandler.java         # Centralized error handling
│   ├── DuplicateResourceException.java
│   ├── InsufficientStockException.java
│   ├── InvalidOrderStateException.java
│   └── ResourceNotFoundException.java
├── model/
│   ├── User.java                           # R2DBC entity
│   ├── UserRole.java                       # ADMIN, CUSTOMER
│   ├── Product.java
│   ├── Order.java
│   ├── OrderItem.java
│   ├── OrderStatus.java                    # State machine enum
│   └── InventoryLog.java                   # Stock audit trail
├── repository/
│   ├── UserRepository.java
│   ├── ProductRepository.java
│   ├── OrderRepository.java
│   ├── OrderItemRepository.java
│   └── InventoryLogRepository.java
├── security/
│   ├── JwtService.java                     # Token generation & validation
│   ├── JwtAuthenticationManager.java       # Reactive auth manager
│   └── SecurityContextRepository.java      # Extracts JWT from headers
└── service/
    ├── UserService.java                    # Registration, login, BCrypt
    ├── ProductService.java                 # CRUD, stock reserve/release, audit
    ├── OrderService.java                   # Order lifecycle + state machine
    └── NotificationService.java            # SSE Sink-based event publisher

src/main/resources/
├── application.yml                         # App configuration (PostgreSQL R2DBC)
├── schema.sql                              # DDL (PostgreSQL, auto-run on startup)
└── data.sql                                # Idempotent seed data (ON CONFLICT)

docker-compose.yml                          # PostgreSQL 16 container
Dockerfile                                  # Multi-stage app image
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 21** (Amazon Corretto, Temurin, or any JDK 21+)
- **Maven 3.8+**
- **Docker Desktop** (running)

### Run Locally

```bash
# Clone the repository
git clone <repo-url>
cd reactive-order-service

# 1. Start PostgreSQL via Docker
docker compose up -d

# 2. Verify the database is healthy
docker ps --filter name=reactive-order-db

# 3. Start the application
mvn spring-boot:run
```

### Start the React Frontend

Open a new terminal window:

```bash
cd frontend
npm install
npm run dev
```

The frontend will be available at **http://localhost:5173** and will automatically proxy API requests to the backend at port 8080.

The application starts on **http://localhost:8080** connected to PostgreSQL running in Docker.

> **Data is persistent** — restarts preserve your data via Docker volume. Seed data uses `ON CONFLICT DO NOTHING` / `WHERE NOT EXISTS` for safe re-runs.

### Useful URLs

| URL                                             | Description          |
|-------------------------------------------------|----------------------|
| http://localhost:8080/swagger-ui.html            | Swagger UI           |
| http://localhost:8080/api-docs                   | OpenAPI JSON spec    |
| http://localhost:8080/actuator/health            | Health check         |

---

## 👤 Default Users

The application is seeded with two users on startup:

| Username   | Password       | Role       | Description              |
|------------|----------------|------------|--------------------------|
| `admin`    | `admin123`     | `ADMIN`    | Full access to all APIs  |
| `john_doe` | `customer123`  | `CUSTOMER` | Can browse, order, cancel|

> Passwords are BCrypt-encoded at runtime by `DataInitializer`.

---

## 📡 API Reference

All responses follow a consistent wrapper format:

```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-04-23T21:45:00"
}
```

### 1. Authentication

| Method | Endpoint             | Auth | Description                |
|--------|----------------------|------|----------------------------|
| POST   | `/api/auth/register` | ❌    | Register a new customer    |
| POST   | `/api/auth/login`    | ❌    | Login and receive JWT token|

**Register:**
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "jane_doe",
    "password": "secret123",
    "email": "jane@example.com",
    "fullName": "Jane Doe"
  }'
```

**Login:**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "admin123"
  }'
```

**Response** — save the `token` for authenticated requests:
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "username": "admin",
    "role": "ADMIN"
  }
}
```

> Use the token in subsequent requests as: `Authorization: Bearer <token>`

---

### 2. Products

| Method | Endpoint                           | Auth     | Description                     |
|--------|------------------------------------|----------|---------------------------------|
| GET    | `/api/products`                    | ❌        | List all active products        |
| GET    | `/api/products/{id}`               | ❌        | Get product by ID               |
| GET    | `/api/products/search?name=...`    | ❌        | Search products by name         |
| GET    | `/api/products/category/{cat}`     | ❌        | Filter by category              |
| POST   | `/api/products`                    | 🔐 ADMIN | Create a new product            |
| PUT    | `/api/products/{id}`               | 🔐 ADMIN | Update a product                |
| DELETE | `/api/products/{id}`               | 🔐 ADMIN | Soft-delete a product           |
| GET    | `/api/products/low-stock?threshold=10` | 🔐 ADMIN | Get low-stock products     |
| GET    | `/api/products/{id}/inventory-log` | 🔐 ADMIN | Get stock change audit trail    |

**Create Product (Admin):**
```bash
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin-token>" \
  -d '{
    "name": "Wireless Mouse",
    "description": "Ergonomic wireless mouse with USB-C",
    "price": 59.99,
    "stock": 200,
    "category": "ELECTRONICS"
  }'
```

---

### 3. Orders

| Method | Endpoint                  | Auth       | Description                          |
|--------|---------------------------|------------|--------------------------------------|
| POST   | `/api/orders`             | 🔐 User    | Place a new order (reserves stock)   |
| GET    | `/api/orders/my-orders`   | 🔐 User    | Get authenticated user's orders      |
| GET    | `/api/orders/{id}`        | 🔐 User    | Get order details by ID              |
| PATCH  | `/api/orders/{id}/cancel` | 🔐 User    | Cancel order (releases stock)        |

**Place Order:**
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "items": [
      { "productId": 1, "quantity": 1 },
      { "productId": 2, "quantity": 2 }
    ],
    "shippingAddress": "123 Main St, City, State 12345",
    "notes": "Please leave at the door"
  }'
```

**Cancel Order:**
```bash
curl -X PATCH http://localhost:8080/api/orders/1/cancel \
  -H "Authorization: Bearer <token>"
```

---

### 4. Admin

| Method | Endpoint                              | Auth     | Description                            |
|--------|---------------------------------------|----------|----------------------------------------|
| GET    | `/api/admin/orders`                   | 🔐 ADMIN | Get all orders in the system           |
| GET    | `/api/admin/orders/status/{status}`   | 🔐 ADMIN | Filter orders by status                |
| PATCH  | `/api/admin/orders/{id}/status?status=CONFIRMED` | 🔐 ADMIN | Update order status (validated) |

**Update Order Status:**
```bash
curl -X PATCH "http://localhost:8080/api/admin/orders/1/status?status=CONFIRMED" \
  -H "Authorization: Bearer <admin-token>"
```

---

### 5. Notifications (SSE)

| Method | Endpoint                  | Auth    | Description                           |
|--------|---------------------------|---------|---------------------------------------|
| GET    | `/api/notifications/orders` | 🔐 User | SSE stream of real-time order events |

**Subscribe to Order Events:**
```bash
curl -N http://localhost:8080/api/notifications/orders \
  -H "Authorization: Bearer <token>" \
  -H "Accept: text/event-stream"
```

**Event types received:**
- `ORDER_CREATED` — when a new order is placed
- `STATUS_CHANGED` — when an order status is updated
- `ORDER_CANCELLED` — when an order is cancelled

**Example SSE event:**
```
data:{"eventType":"STATUS_CHANGED","orderId":1,"userId":2,"oldStatus":"PENDING","newStatus":"CONFIRMED","timestamp":"2026-04-23T21:30:00"}
```

---

### 6. Actuator

| Endpoint                  | Auth | Description         |
|---------------------------|------|---------------------|
| `/actuator/health`        | ❌    | Application health  |
| `/actuator/info`          | ❌    | Application info    |
| `/actuator/metrics`       | 🔐    | Metrics dashboard   |
| `/actuator/env`           | 🔐    | Environment details |

---

## 🔄 Order State Machine

Orders follow a strict state machine. Only valid transitions are allowed:

```
                    ┌─────────────┐
                    │   PENDING   │
                    └──────┬──────┘
                           │
                ┌──────────┼──────────┐
                ▼                     ▼
         ┌──────────┐          ┌───────────┐
         │CONFIRMED │          │ CANCELLED │
         └─────┬────┘          └───────────┘
               │                     ▲
               ▼                     │
        ┌────────────┐               │
        │ PROCESSING ├───────────────┘
        └──────┬─────┘
               │
               ▼
         ┌──────────┐
         │  SHIPPED  │
         └─────┬────┘
               │
               ▼
        ┌────────────┐
        │  DELIVERED  │
        └──────┬─────┘
               │
               ▼
        ┌────────────┐
        │  REFUNDED   │
        └────────────┘
```

**Transition Rules:**

| From          | Allowed To                      |
|---------------|---------------------------------|
| `PENDING`     | `CONFIRMED`, `CANCELLED`        |
| `CONFIRMED`   | `PROCESSING`, `CANCELLED`       |
| `PROCESSING`  | `SHIPPED`, `CANCELLED`          |
| `SHIPPED`     | `DELIVERED`                     |
| `DELIVERED`   | `REFUNDED`                      |
| `CANCELLED`   | *(terminal state)*              |
| `REFUNDED`    | *(terminal state)*              |

> Invalid transitions return a `409 Conflict` error.

---

## 🗄 Database Schema

Five tables with proper indexing and foreign key constraints:

| Table           | Description                                      |
|-----------------|--------------------------------------------------|
| `users`         | User accounts with BCrypt passwords and roles    |
| `products`      | Product catalog with stock tracking              |
| `orders`        | Orders with status, total amount, shipping info  |
| `order_items`   | Line items linking orders to products            |
| `inventory_log` | Audit trail of all stock changes (reserve/release)|

**ER Diagram:**

```
users 1───────∞ orders 1───────∞ order_items ∞───────1 products
                                                         │
                                                    1────∞
                                                   inventory_log
```

---

## 🔐 Security Model

| Endpoint Pattern              | Access Level        |
|-------------------------------|---------------------|
| `POST /api/auth/**`           | Public              |
| `GET /api/products/**`        | Public              |
| `GET /actuator/health,info`   | Public              |
| `GET /swagger-ui/**`          | Public              |
| `POST,PUT,DELETE /api/products/**` | ADMIN only     |
| `GET /api/products/low-stock` | ADMIN only          |
| `/api/admin/**`               | ADMIN only          |
| `/api/orders/**`              | Authenticated users |
| `/api/notifications/**`       | Authenticated users |

**JWT Token flow:**
1. Client calls `/api/auth/login` with credentials
2. Server returns a signed JWT (valid for 24 hours)
3. Client includes `Authorization: Bearer <token>` on all subsequent requests
4. `SecurityContextRepository` extracts and validates the token per request

---

## 🐳 Docker

### PostgreSQL Database (docker-compose)

```bash
# Start the database
docker compose up -d

# Stop the database (data preserved in volume)
docker compose down

# Stop and wipe all data
docker compose down -v
```

**Container details:**

| Property       | Value                      |
|----------------|----------------------------|
| Container name | `reactive-order-db`        |
| Image          | `postgres:16-alpine`       |
| Port           | `5432`                     |
| Database       | `orderdb`                  |
| Username       | `orderuser`                |
| Password       | `orderpass`                |
| Volume         | `pgdata` (persistent)      |

### Application Docker Image

```bash
# Build the app image (multi-stage: JDK for compile, JRE for runtime)
docker build -t reactive-order-service .

# Run the app container (connects to host's PostgreSQL)
docker run -p 8080:8080 \
  -e SPRING_R2DBC_URL=r2dbc:postgresql://host.docker.internal:5432/orderdb \
  -e SPRING_R2DBC_USERNAME=orderuser \
  -e SPRING_R2DBC_PASSWORD=orderpass \
  reactive-order-service
```

The Docker image:
- Uses **Eclipse Temurin JDK 21 Alpine** for building
- Uses **Eclipse Temurin JRE 21 Alpine** for runtime (~150MB final image)
- Runs as a non-root `spring` user
- Includes a health check via Actuator

### Connect to the Database Directly

```bash
docker exec -it reactive-order-db psql -U orderuser -d orderdb
```

---

## ⚙ Configuration

Key settings in `application.yml`:

| Property                     | Default                             | Description                    |
|------------------------------|-------------------------------------|--------------------------------|
| `server.port`                | `8080`                              | Server port                    |
| `spring.r2dbc.url`           | `r2dbc:postgresql://localhost:5432/orderdb` | Database connection URL  |
| `spring.r2dbc.pool.max-size` | `20`                                | Max R2DBC connection pool size |
| `jwt.secret`                 | *(Base64 encoded key)*              | JWT signing secret             |
| `jwt.expiration`             | `86400000` (24h)                    | Token validity in milliseconds |
| `logging.level.com.reactivestore` | `DEBUG`                        | Application log level          |

Override any property via environment variables:
```bash
export JWT_SECRET=your-production-secret
export JWT_EXPIRATION=3600000  # 1 hour
```

---

## 📝 License

This project is for educational and portfolio purposes.
