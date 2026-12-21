# Copilot Instructions

This is a JHipster 8.9.0 Spring Boot 3.4 monolith with Java 17 and Maven. Read `AGENTS.md` before making changes.

## Required behavior

1. Preserve tenant isolation. Use `@TenantBusiness Long businessId` and `X-Business-ID`; scope repositories and service operations to the selected business.
2. Use `@RequiredBusinessPermission` and `BusinessPermission` for endpoint authorization. Do not bypass the existing tenant resolver/aspect.
3. Keep domain/repository/service/implementation/web-rest responsibilities separated.
4. Use MapStruct for DTO conversion and Liquibase for schema changes.
5. Make focused changes; do not reformat or revert unrelated working-tree changes.
6. Never add credentials or webhook secrets to source.
7. Billing and Stripe endpoints must use `@TenantBusiness` and `MANAGE_BUSINESS_SETTINGS`; never accept business IDs from request bodies or trust them for customer/session creation.

## Before editing

- Inspect the nearest existing controller/service/repository pattern.
- Check both interfaces and implementations when changing service signatures.
- Check MapStruct mappers and tests when adding DTO/entity fields.
- Check `.jhipster/*.json` when a JHipster entity is involved.

## After editing

- Run `git diff --check`.
- Run `.\mvnw.cmd -q -DskipTests compile`.
- Run the narrowest relevant test class or resource integration test.
- Use `git diff --stat` and `git diff -- <changed-files>` to verify the exact scope.
