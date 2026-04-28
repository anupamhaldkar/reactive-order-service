# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A reactive e-commerce order management system with a Spring WebFlux backend and React frontend. The backend uses R2DBC for non-blocking database access to PostgreSQL, with JWT authentication and role-based access control.

## Development Commands

### Backend (Spring Boot + Java 21)
```bash
cd backend

# Build
mvn clean package

# Run
mvn spring-boot:run

# Run tests
mvn test

# Run single test
mvn test -Dtest=ClassName#methodName
```

### Frontend (React + TypeScript + Vite)
```bash
cd frontend

# Install dependencies
npm install

# Run dev server (proxies /api to localhost:8080)
npm run dev

# Build for production
npm run build

# Lint
npm run lint

# Preview production build
npm run preview
```

### Docker Services
```bash
# Start PostgreSQL and MailDev
docker-compose up -d

# Stop services
docker-compose down
```

## Architecture

### Backend Structure
- **Controller Layer**: REST endpoints in `controller/` package, using reactive types (`Mono<T>`, `Flux<T>`)
- **Service Layer**: Business logic in `service/` package, all methods return reactive types
- **Repository Layer**: R2DBC repositories extending `R2dbcRepository<T, ID>`
- **Security**: JWT-based authentication with `JwtAuthenticationManager` and `JwtService`
- **Models**: JPA-style entities using Spring Data R2DBC annotations (`@Table`, `@Column`)

### Frontend Structure
- **Context Providers**: `AuthContext` (authentication state), `CartContext` (shopping cart), `ToastContext` (notifications)
- **Routing**: React Router with protected routes for authenticated/admin users
- **API Layer**: Centralized `apiFetch` utility in `utils/api.ts` handles JWT tokens and 401 redirects
- **Proxy**: Vite dev server proxies `/api` requests to `http://localhost:8080`

### Key Patterns

**Reactive Programming**: All backend service methods return `Mono<T>` or `Flux<T>`. Never block on reactive streams - use operators like `.flatMap()`, `.zipWhen()`, `.switchIfEmpty()`.

**Order Status Flow**: Orders progress through `PENDING` → `CONFIRMED` → `PROCESSING` → `SHIPPED` → `DELIVERED`. Cancellation is only allowed from `PENDING` state.

**Stock Management**: Stock is reserved atomically when placing orders. Use transactions for operations involving multiple table updates.

**Authentication**: JWT tokens stored in localStorage. The `apiFetch` utility automatically adds `Authorization: Bearer <token>` headers and handles 401 responses by clearing auth state.

## Configuration

- **Backend Config**: `backend/src/main/resources/application.yml` - contains R2DBC connection, JWT secret, mail settings
- **Database Schema**: `backend/src/main/resources/schema.sql` - PostgreSQL schema
- **API Docs**: Swagger UI available at `http://localhost:8080/swagger-ui.html`
- **Actuator**: Health/metrics at `http://localhost:8080/actuator`

## Database

The application uses PostgreSQL with R2DBC. Key tables:
- `users` - user accounts with roles (CUSTOMER, ADMIN)
- `products` - product catalog with stock levels
- `orders` - order headers with status tracking
- `order_items` - line items per order
- `inventory_log` - stock change history for audit trail
