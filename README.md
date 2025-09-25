# Quick Bite Platform

A food delivery web application (single-tenant) inspired by platforms like Zomato. This repository currently contains requirements and high-level architecture planning. Frontend (Angular) and Backend (Spring Boot) will live in separate repositories (or sibling folders) once scaffolded.

## Tech Stack

### Frontend
- Angular (latest LTS; target Angular 18 when scaffolding)
- TypeScript
- HTML / CSS / Bootstrap
- Client-only cart state (no server persistence initially)

### Backend
- Java 21
- Spring Boot 3.2.x (Maven build)
- Spring Web, Spring Security (JWT), Spring Data JPA (Hibernate), Validation
- Database: (Relational; pick MySQL/PostgreSQL at implementation stage). Hibernate ORM.
- JSON logging (structured) with timestamps

### Shared / Infrastructure
- REST API: base path `/api/v1`
- Static image storage: local folder (e.g., `uploads/images`) exposed read-only
- Email (SMTP configurable in admin) for password reset + notifications

## Core Business Rules
1. Loyalty Free Delivery: Every 6th order (after 5 completed DELIVERED orders) has its delivery fee waived.
   - Only orders with status DELIVERED count toward the tally
   - Waiver applies to delivery fee only (not product discounts)
2. Reviews: Users can submit a single immutable review per delivered product (no edit/delete). Admin can approve/hide (moderation required) before public visibility.
3. Soft Delete: Products and Categories use soft delete flags (`active` or `deletedAt`) so historical orders remain consistent.
4. Audit Logging: All admin-side create/update/delete operations on critical entities (Product, Category, Order status changes, Review moderation, User role changes) are recorded with timestamp, admin ID, action type, entity reference, and diff snapshot where feasible. Retention: kept indefinitely (admin UI to purge selected logs).
5. Order Lifecycle States: PENDING_PAYMENT -> PAID -> PREPARING -> OUT_FOR_DELIVERY -> DELIVERED -> CANCELLED.
6. Delivery Fee: Flat 45.00 INR unless waived by loyalty rule.

## Angular Project Structure (Target)
```
src/
  app/
    admin/
      admin.module.ts
      admin-routing.module.ts
      admin-dashboard/
      category/
      product/
      orders/
      customers/
      login/
    user/
      user.module.ts
      user-routing.module.ts
      user-dashboard/
      product-list/
      cart/
      checkout/
      user-profile/
      product-detail/           (added)
      order-history/            (added)
      review/                   (added for posting reviews)
    shared/
      models/
      services/
      components/
        header/
        loyalty-badge/          (added)
        rating-stars/           (added)
        notifications/          (added toast service)
  assets/
    images/
  environments/
```

## Backend Package Layout (Planned)
```
com.quickbite
  config/            (security, cors, jackson, swagger)
  security/          (jwt filters, util, auth entry point)
  auth/              (controllers, DTOs, services)
  user/              (entity, repo, service)
  category/
  product/
  order/
  review/
  loyalty/
  audit/
  common/            (exceptions, dto base, mappers)
  storage/           (image storage service)
```

## Entities (Initial Fields Sketch)
- User: id, email, passwordHash, roles, name, phone, createdAt, enabled
- Category: id, name, description, active, createdAt, updatedAt
- Product: id, categoryId, name, description, price, imagePath, active, createdAt, updatedAt
- Order: id, userId, address (embedded or relation), status, subtotal, deliveryFee, discount, total, freeDeliveryApplied, createdAt, updatedAt
- OrderItem: id, orderId, productId, productNameSnapshot, unitPrice, quantity, lineTotal
- Review: id, userId, productId, rating (1-5), comment, approved, createdAt
- AuditLog: id, actorUserId, actionType, entityType, entityId, beforeJson, afterJson, createdAt

## Loyalty Rule Implementation Concept
```
boolean isFreeDeliveryApplicable(Long userId) {
  long deliveredCount = orderRepository.countByUserIdAndStatus(userId, DELIVERED);
  return (deliveredCount + 1) % 6 == 0; // applies on 6,12,18,...
}
```
Applied during order pricing calculation before persistence.

## Reviews Flow
1. User sees review form only when order item status belongs to a DELIVERED order and no existing review for that product by same user.
2. Submission stored as unapproved (approved=false) -> admin moderation queue.
3. Admin can approve/hide (toggle).

## Audit Logging Strategy
- Implement via Spring AOP or explicit service calls.
- Wrap all admin mutation endpoints -> create `AuditLog` entries capturing minimal diff.
- Provide paginated logs with filters (entityType, actor, date range).

## Security & Auth
- JWT access tokens (short-lived) + refresh token endpoint (later phase) or re-login first iteration.
- Password hashing: BCrypt
- Role-based method security (`@PreAuthorize`) for admin endpoints.
- Email-based password reset: token stored in separate table (PasswordResetToken) with 15–30 min expiry.

## Image Handling
- Upload directory (configurable): `uploads/images`
- Validate MIME + size <= 2MB
- Serve via `/images/**` static resource mapping (read-only)
- File naming: UUID + original extension

## Logging
- JSON format via Logback configuration (include timestamp, traceId if later adding tracing)

## Pagination & Sorting
- REST endpoints accept `page`, `size`, `sort` parameters; default size 20; max enforced (e.g., 100). Frontend offers dynamic page size selection.

## Open Questions (All Answered / Resolved)
Currently no outstanding questions. Further decisions: choose relational database vendor (recommend PostgreSQL) and whether to implement refresh tokens in MVP.

## Next Steps
1. Scaffold backend project (Maven) with dependencies & base packages.
2. Add initial entities + repositories.
3. Add loyalty & audit stubs.
4. Scaffold Angular project + module structure.
5. Implement auth & JWT.
6. Product & category CRUD.
7. Order placement + pricing (loyalty).
8. Review submission + moderation.
9. Email (password reset + order confirmation).
10. Tests (service + controller slices).
11. Dockerization & environment properties separation.

## Versioning & Environments
- Environments: `dev`, `test`, `prod` (profiles) with distinct `application-<profile>.yml`.
- API version in URL: `/api/v1`.

## Initial .gitignore Highlights (Planned)
- Backend: target/, .idea/, *.iml, logs/, uploads/
- Frontend: node_modules/, dist/, .angular/cache/

## License
To be decided.

---
This document will evolve as implementation proceeds.
