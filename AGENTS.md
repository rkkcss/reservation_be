# AI Agent Context

## Project

- Java 17 Spring Boot 3.4 backend generated with JHipster 8.9.0.
- Maven wrapper: use `.\mvnw.cmd` on Windows.
- Main package: `hu.daniinc.reservation`.
- SQL backend: H2 for development, PostgreSQL for production.
- Authentication: session based.
- No frontend client is generated in this repository.

## Source Layout

- `domain/`: JPA entities and enums.
- `repository/`: Spring Data repositories and projections.
- `service/`: service interfaces, DTOs, mappers, specifications, jobs, and Quartz integration.
- `service/impl/`: service implementations.
- `web/rest/`: REST controllers and REST error types.
- `security/`: authentication, tenant, role, and permission handling.
- `config/`: application configuration.
- `src/main/resources/config/liquibase/`: Liquibase schema changes.
- `.jhipster/*.json`: JHipster entity definitions.

## Architecture Rules

- Keep JPA entities in `domain/`.
- Repository interfaces belong in `repository/`.
- Put business logic in `service/impl/`, not in controllers.
- Controllers should validate HTTP input and delegate to services.
- DTO/entity conversion belongs in MapStruct mappers.
- Liquibase changesets are required for persistent entity/schema changes.
- Preserve package and layer boundaries enforced by `TechnicalStructureTest`.
- Do not import `web/rest` types from `service` or `security` when implementing new code. This repository currently has legacy violations, so do not expand them.

## Tenant And Authorization

- `X-Business-ID` identifies the selected tenant business.
- Use `@TenantBusiness` on controller `Long businessId` parameters.
- `@TenantBusiness(required = false)` is allowed only for flows that genuinely support no selected business.
- Use `@RequiredBusinessPermission` for operation-level business permissions.
- Use `BusinessPermission` values from `domain/enumeration/BusinessPermission.java`.
- Every entity operation must be scoped by `businessId`; never accept a tenant entity ID and only filter by the global entity ID.
- Repository methods should verify both entity and tenant ownership when updating, reading, or deleting tenant data.
- Avoid adding a separate permission check when the existing resolver/aspect already covers the endpoint.
- If a route also contains a business ID in its path, treat it as a route value and verify it matches `@TenantBusiness`. Use the tenant value for service/repository operations after the match.

## Coding Conventions

- Follow the surrounding JHipster style and existing exception types.
- Use constructor injection.
- Prefer `Optional.orElseThrow(...)` and Spring HTTP exceptions or project exceptions consistently with nearby code.
- Use MapStruct instead of manual entity/DTO conversion.
- Use Jakarta Validation annotations on request DTO fields.
- Use parameter names and public method names that match JHipster and existing interfaces.
- Keep changes surgical; do not reformat unrelated files.
- Do not revert unrelated dirty changes or generated files.
- Do not commit secrets, Stripe keys, OAuth secrets, or local database credentials.

## Maven Commands

- Compile: `.\mvnw.cmd -q -DskipTests compile`
- Test: `.\mvnw.cmd test`
- Full verify: `.\mvnw.cmd verify`
- Run locally: `.\mvnw.cmd`

Run the smallest relevant test first, then compile or verify if the change affects shared code.

## Validation

- Before finishing implementation, run `git diff --check`.
- Run focused tests when available.
- Run `.\mvnw.cmd -q -DskipTests compile` at minimum for Java changes.
- Report baseline test failures separately from failures introduced by the change.
- Do not treat generated `target/` output or `uploaded-images/` as source changes.

## Stripe And Billing

- Stripe webhook handling must use the configured webhook signature verification.
- Keep secret keys and webhook secrets in environment/application configuration, never in Java source.
- Treat subscription and webhook updates transactionally and make event handling idempotent.
- Preserve `SubscriptionStatus` and plan-limit semantics.
- Billing and Stripe session endpoints must resolve the business with `@TenantBusiness`, require `MANAGE_BUSINESS_SETTINGS`, and must not accept a caller-controlled business ID.

## Stripe Webhooks

- The public `/api/webhooks/stripe` route is signature-protected; do not add tenant permission annotations or require a session, and do not expose it through the normal authenticated API flow.
- Verify the raw request payload and `Stripe-Signature` header with `Webhook.constructEvent`; return `400` for invalid signatures and `500` for processing failures.
- Keep webhook event dispatch in `StripeWebhookController`; keep subscription, customer, invoice, and plan mutations in `SubscriptionService`/`SubscriptionServiceImpl`.
- Resolve webhook-only business ownership from trusted Stripe identifiers or Stripe objects, never from caller-provided request bodies or mutable route parameters.
- Every event handler must be safe for replay: re-fetch or reconcile state when needed, avoid duplicate subscription records, and preserve the FREE plan fallback semantics.
- Add focused webhook tests for signature verification, supported event types, deserialization failures, unknown Stripe customers/prices, and replayed events.
