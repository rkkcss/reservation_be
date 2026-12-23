---
applyTo: "src/main/java/hu/daniinc/reservation/**/*Billing*.java,src/main/java/hu/daniinc/reservation/**/*Subscription*.java,src/main/java/hu/daniinc/reservation/**/*Stripe*.java,src/main/java/hu/daniinc/reservation/config/StripeConfig.java,src/test/**/*Billing*.java,src/test/**/*Subscription*.java,src/test/**/*Stripe*.java"
---

# Stripe And Billing Changes

- Preserve the separation between HTTP endpoint validation and Stripe/domain mutations.
- Billing resources resolve the tenant with `@TenantBusiness` and require `MANAGE_BUSINESS_SETTINGS`; never accept a business ID in a request body or construct Stripe customers/sessions from an untrusted tenant identifier.
- Webhook endpoints verify `Stripe-Signature` against the configured webhook secret. Never log secret values or raw credentials.
- Signature failures are invalid requests (`400`). Event-processing failures should be logged with event ID/type and return `500` so Stripe retries safely.
- Subscription updates must be transactional and idempotent. Replayed events must not create duplicate subscriptions or reverse a newer Stripe state.
- Preserve `SubscriptionStatus`, plan-limit checks, Stripe customer IDs, and FREE-plan fallback behavior.
- Use the existing `SubscriptionService` methods rather than duplicating Stripe or subscription logic in controllers.
- Run focused tests for billing/subscription behavior, then compile the project.
