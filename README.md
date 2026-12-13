# Order Management API

A Spring Boot modular monolith for user accounts, a product catalogue and transactional order management.

The codebase is organised by technical responsibility: controllers, services, repositories and domain entities, with shared request/response DTOs and MapStruct mappers.

## Stack

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.2.0 |
| Build | Gradle 9.9.4 (Kotlin DSL) |
| Database | PostgreSQL 16 |
| Migrations | Liquibase (XML) |
| Security | Spring Security, JJWT 0.13.0, BCrypt |
| Persistence | Spring Data JPA / Hibernate |
| Mapping | MapStruct 1.6.3 |
| Documentation | springdoc OpenAPI 3 + Swagger UI |
| Testing | JUnit 5, Mockito, Testcontainers, REST Assured 6.0.1 |

## Features

- Public signup and login with BCrypt password hashing.
- Stateless JWT authentication with role-based authorization.
- Current-user profile endpoint that never trusts a client-supplied user id.
- Public, paginated product catalogue with search and price filters.
- ADMIN-only product create, update and delete.
- Atomic order creation with pessimistic stock locking.
- Unit-price snapshots so later price changes never rewrite order history.
- Order history, order detail with ownership checks, and cancellation.
- Cancellation restores stock exactly once and is limited to pending orders.
- Consistent JSON error responses, CORS configuration and OpenAPI documentation.

## Project layout

```text
src/main/java/com/mohamed/ordermanagement
├── common/          shared responses, exceptions and pagination DTOs
├── config/          security, CORS and OpenAPI configuration
├── controller/      user, product and order endpoints
├── domain/          JPA entities and domain types
│   ├── order/       order, order items and order status
│   ├── pagination/  pagination abstraction returned by services
│   ├── product/     product entity
│   └── user/        user entity and roles
├── dto/             request and response records
├── mapper/          MapStruct mappers, used at controller level
├── repository/      Spring Data repositories and specifications
├── security/        JWT service, filter, entry points and handlers
└── service/         user, authentication, product and order services
```

Database migrations live in `src/main/resources/db/changelog`.

## Business rules

### Users

- Signup always creates a `USER` account. The client cannot choose a role.
- Emails are trimmed and lowercased before validation and storage.
- Emails are unique; a duplicate registration returns `409`.
- Passwords and confirmation must match and satisfy the request validation rules.
- ADMIN accounts are created through a controlled database update, not public signup.

### Products

- Price must be positive; stock must be zero or positive.
- Catalogue reads are public.
- Writes require the `ADMIN` role.
- `search` matches the name or description, case-insensitively.
- `minPrice` and `maxPrice` are inclusive; an inverted range returns `400`.
- Page size is limited to `100`.

### Orders

- An order must contain between 1 and 100 items; every quantity must be positive.
- Duplicate product lines are merged before stock validation.
- Products are locked with `PESSIMISTIC_WRITE` in ascending id order to reduce deadlocks.
- Stock is validated before any mutation.
- Stock is decreased inside the same transaction that creates the order.
- The unit price is copied into `t_order_items`; totals use the snapshot price.
- Any failure rolls back the order and every stock change.
- Users can only see their own order history.
- Owners and administrators can read an order; other users receive `403`.
- Only `EN_ATTENTE` orders can be cancelled.
- Cancellation locks the order, restores stock and cannot restore it twice.
- `PAYEE` and `ANNULEE` orders cannot be cancelled.

Order statuses:

```text
EN_ATTENTE -> PAYEE
EN_ATTENTE -> ANNULEE
```

## API

All endpoints are mounted at the root of the application.

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| POST | `/signup` | Public | Register a `USER` account |
| POST | `/login` | Public | Authenticate and receive a JWT |
| GET | `/me` | Authenticated | Current user profile |
| GET | `/product` | Public | Paginated catalogue |
| GET | `/product/{id}` | Public | Product detail |
| POST | `/product` | ADMIN | Create a product |
| PUT | `/product/{id}` | ADMIN | Update a product |
| DELETE | `/product/{id}` | ADMIN | Delete a product |
| POST | `/order` | Authenticated | Create an order |
| GET | `/order` | Authenticated | Current user's order history |
| GET | `/order/{id}` | Owner or ADMIN | Order detail |
| PATCH | `/order/{id}/cancel` | Owner or ADMIN | Cancel a pending order |

### Authentication

Send the access token as a Bearer token:

```http
Authorization: Bearer <accessToken>
```

### Examples

Register:

```bash
curl -X POST http://localhost:8080/signup \
  -H 'Content-Type: application/json' \
  -d '{
    "email": "buyer@example.com",
    "password": "Password123!",
    "confirmPassword": "Password123!"
  }'
```

Login:

```bash
curl -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"buyer@example.com","password":"Password123!"}'
```

Response:

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

Get the current profile:

```bash
curl http://localhost:8080/me \
  -H "Authorization: Bearer $TOKEN"
```

Create an order:

```bash
curl -X POST http://localhost:8080/order \
  -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"items":[{"productId":"7c9e6679-7425-40de-944b-e07fc1f90ae7","quantity":2}]}'
```

Order response:

```json
{
  "id": "b3d03a54-2f21-4a72-9a54-6ac1e9ec1b31",
  "status": "EN_ATTENTE",
  "totalAmount": 200.00,
  "createdAt": "2026-12-13T00:00:00",
  "items": [
    {
      "productId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      "productName": "Phone",
      "quantity": 2,
      "unitPrice": 100.00,
      "subtotal": 200.00
    }
  ]
}
```

Browse the catalogue:

```bash
curl 'http://localhost:8080/product?search=phone&minPrice=100&maxPrice=1000&page=0&size=10'
```

Cancel an order:

```bash
curl -X PATCH http://localhost:8080/order/{id}/cancel \
  -H "Authorization: Bearer $TOKEN"
```

### Error format

All handled errors share the same shape:

```json
{
  "timestamp": "2026-12-13T00:00:00Z",
  "status": 409,
  "error": "CONFLICT",
  "message": "Insufficient stock for product Laptop (requested 99, available 1)",
  "path": "/order"
}
```

## Configuration

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `JWT_SECRET` | Yes | none | JWT signing secret, at least 32 characters |
| `JWT_EXPIRATION` | No | `PT1H` | Token lifetime (ISO-8601 duration) |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/order_management` | JDBC URL |
| `DB_USERNAME` | No | `postgres` | Database user |
| `DB_PASSWORD` | No | `postgres` | Database password |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:3000,http://localhost:5173` | Comma-separated origins |
| `SERVER_PORT` | No | `8080` | HTTP port |
| `POSTGRES_PASSWORD` | Compose only | `postgres` | Password for the Compose database |

`JWT_SECRET` has no default: the application will not start without it.

## Run locally

Prerequisites: Java 21 and a PostgreSQL database (Docker is enough).

Start PostgreSQL:

```bash
docker run -d --name order-management-db \
  -e POSTGRES_DB=order_management \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16-alpine
```

Run the application:

```bash
export JWT_SECRET='dev-only-secret-key-for-order-management-0123456789'
./gradlew bootRun
```

Liquibase creates and updates the schema on startup.

- API: <http://localhost:8080/product>
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

## Run with Docker Compose

```bash
cp .env.example .env
# edit .env and set a real JWT_SECRET of at least 32 characters
docker compose up --build
```

Services:

- Application: <http://localhost:8080>
- PostgreSQL: `localhost:5432`
- Swagger UI: <http://localhost:8080/swagger-ui.html>

Database data is stored in the `postgres-data` volume. Stop and remove it with:

```bash
docker compose down -v
```

## Create an administrator

Public signup cannot create administrators. Register the account first, then promote it:

```bash
docker compose exec db psql -U postgres -d order_management \
  -c "UPDATE t_users SET c_role = 'ADMIN' WHERE c_email = 'admin@example.com';"
```

Log in again afterwards so the new role is included in the JWT.

## Tests

```bash
./gradlew test
```

The suite currently contains **70 tests**:

- JWT generation and validation tests.
- Authentication service tests.
- User signup and profile service tests.
- Product service tests for create, update, delete, validation and pagination.
- Order service tests for stock, snapshots, aggregation, ownership and cancellation.
- End-to-end HTTP integration tests that bootstrap the real application against PostgreSQL and verify:
  - signup, login and profile;
  - public catalogue and ADMIN authorization;
  - order creation, price snapshots and stock changes;
  - rollback when an order references a missing product;
  - insufficient-stock rejection;
  - cancellation and exactly-once stock restoration;
  - order ownership and per-user history isolation;
  - concurrent orders for the last unit, proving overselling is prevented.

Docker must be running for the Testcontainers integration tests.
