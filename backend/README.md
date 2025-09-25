# QuickBite Backend API

Base path: `/api/v1`

## Auth
- POST `/auth/login` — login, returns JWT
- POST `/auth/register` — register, returns JWT

## Products
- GET `/products` — list products
  - Query: `page`, `size`, `q`, `categoryId`, `sort` (`name|price|id|createdAt|updatedAt`), `dir` (`asc|desc`)
  - Caching & ETag: first page default supports ETag; send `If-None-Match` to receive `304`
- GET `/products/{id}` — product details
- Admin:
  - POST `/products` — create
  - PUT `/products/{id}` — update
  - DELETE `/products/{id}` — soft delete

## Categories
- GET `/categories/paged` — paginated categories

## Reviews
- POST `/reviews` — create (moderated)
- POST `/reviews/{id}/approve` — admin approve
- POST `/reviews/{id}/helpful` — mark helpful (idempotent per user)
- GET `/reviews/{productId}/average` — cached average rating

## Cart
- GET `/cart` — get current cart
- POST `/cart/item` — add/update/remove (quantity=0 removes)
- DELETE `/cart` — clear cart

## Checkout
- POST `/checkout` — creates order from cart, returns summary (subtotal, deliveryFee, total, freeDeliveryApplied)

## Orders
- GET `/orders` — current user orders
- GET `/orders/{id}` — current order details
- Admin:
  - PUT `/orders/{id}/status` — update status (`NEW→PREPARING→DISPATCHED→DELIVERED|CANCELED`)

## User Profile
- GET `/users/me` — profile
- PUT `/users/me` — update name/email/phone
- POST `/users/me/password` — change password

## Users (Admin)
- GET `/admin/users` — paginated list
- POST `/admin/users/{id}/deactivate` — disable user
- POST `/admin/users/{id}/activate` — enable user

## Loyalty
- GET `/loyalty/status` — returns `ordersCompleted`, `ordersUntilFree`, `nextFree`

## Images
- POST `/images/upload` — upload image (admin). Types: jpeg/png/webp, size ≤ 2MB, max 2000x2000.
  - Response `{ url, filename, size }`
  - Static files served under `/<upload-dir>/...` (default `/uploads/images/...`).

## Rate limiting
- Login and product listing protected by fixed-window limiter; 429 with `retryAfterSeconds` on exceed.

## Metrics & Actuator
- Actuator exposed: `/api/v1/actuator/{health,info,metrics,prometheus}`
- Custom meters: `products.list.timer`, `ratelimit.decisions{outcome}`

## Errors
- JSON error payloads via global handler.
  - 400: validation/business errors
  - 401: unauthenticated
  - 403: forbidden
  - 404: not found
  - 429: rate limit exceeded `{ code: "RATE_LIMIT", retryAfterSeconds: N }`

## Security
- JWT via `Authorization: Bearer <token>`
- Roles: `ROLE_USER`, `ROLE_ADMIN`

## CORS
- Allowed origins (configurable): `http://localhost:4200`

## Dev data seeding
- A small dev-only seeder inserts one category and a few products when the database is empty.
- Active only when Spring profile `dev` or `local` is enabled.

Run with dev profile:
- Maven:
  - mvn spring-boot:run -Dspring-boot.run.profiles=dev
- Jar:
  - java -jar target/quickbite-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev

Verify quickly:
- GET http://localhost:8080/api/v1/actuator/health
- GET http://localhost:8080/api/v1/products?page=0&size=5

