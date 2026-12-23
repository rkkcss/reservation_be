package hu.daniinc.reservation.web.rest;

import com.stripe.exception.StripeException;
import hu.daniinc.reservation.domain.Subscription;
import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.domain.enumeration.BusinessRole;
import hu.daniinc.reservation.security.annotation.RequireBusinessRole;
import hu.daniinc.reservation.security.annotation.RequiredBusinessPermission;
import hu.daniinc.reservation.security.annotation.TenantBusiness;
import hu.daniinc.reservation.service.BillingService;
import hu.daniinc.reservation.service.PlanService;
import hu.daniinc.reservation.service.SubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/billing")
public class BillingResource {

    private final BillingService billingService;
    private final SubscriptionService subscriptionService;
    private final PlanService planService;

    public BillingResource(BillingService billingService, SubscriptionService subscriptionService, PlanService planService) {
        this.billingService = billingService;
        this.subscriptionService = subscriptionService;
        this.planService = planService;
    }

    @GetMapping("/plans")
    public ResponseEntity<java.util.List<PlanDto>> getPlans() {
        java.util.List<PlanDto> plans = planService.findAllActive()
            .stream()
            .map(plan ->
                new PlanDto(
                    plan.getCode(),
                    plan.getName(),
                    plan.getPriceInMinorUnits(),
                    plan.getCurrency(),
                    plan.getMaxProviders(),
                    plan.isSmsReminders(),
                    plan.getStripePriceId() != null &&
                        (plan.getStripePriceId().startsWith("price_") || plan.getStripePriceId().startsWith("prod_"))
                )
            )
            .toList();
        return ResponseEntity.ok(plans);
    }

    @PostMapping("/checkout")
    @RequireBusinessRole(BusinessRole.OWNER)
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<Map<String, String>> createCheckout(@TenantBusiness Long businessId, @Valid @RequestBody CheckoutRequest request)
        throws StripeException {
        String url = billingService.createCheckoutUrl(businessId, request.planCode());
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/portal")
    @RequireBusinessRole(BusinessRole.OWNER)
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<Map<String, String>> createPortal(@TenantBusiness Long businessId) throws StripeException {
        String url = billingService.createPortalUrl(businessId);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/sync")
    @RequireBusinessRole(BusinessRole.OWNER)
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<Map<String, String>> syncSubscription(@TenantBusiness Long businessId) throws StripeException {
        subscriptionService.reconcileFromStripe(businessId);
        return ResponseEntity.ok(Map.of("status", "synced"));
    }

    @GetMapping("/current")
    public ResponseEntity<SubscriptionDto> getCurrent(@TenantBusiness Long businessId) {
        Subscription sub = subscriptionService.getCurrent(businessId);
        return ResponseEntity.ok(
            new SubscriptionDto(
                sub.getPlan().getCode(),
                sub.getPlan().getName(),
                sub.getStatus().name(),
                sub.getCurrentPeriodEnd() != null ? sub.getCurrentPeriodEnd().toString() : null,
                sub.getPlan().getMaxProviders(),
                sub.getPlan().isSmsReminders(),
                sub.isCancelAtPeriodEnd()
            )
        );
    }

    public record CheckoutRequest(@NotBlank String planCode) {}

    public record SubscriptionDto(
        String planCode,
        String planName,
        String status,
        String currentPeriodEnd,
        int maxProviders,
        boolean smsReminders,
        boolean cancelAtPeriodEnd
    ) {}

    public record PlanDto(
        String code,
        String name,
        long priceInMinorUnits,
        String currency,
        int maxProviders,
        boolean smsReminders,
        boolean selectable
    ) {}
}
