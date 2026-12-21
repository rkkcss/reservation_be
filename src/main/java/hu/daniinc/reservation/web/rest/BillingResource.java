package hu.daniinc.reservation.web.rest;

import com.stripe.exception.StripeException;
import hu.daniinc.reservation.domain.Subscription;
import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.security.annotation.RequiredBusinessPermission;
import hu.daniinc.reservation.security.annotation.TenantBusiness;
import hu.daniinc.reservation.service.BillingService;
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

    public BillingResource(BillingService billingService, SubscriptionService subscriptionService) {
        this.billingService = billingService;
        this.subscriptionService = subscriptionService;
    }

    @PostMapping("/checkout")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<Map<String, String>> createCheckout(@TenantBusiness Long businessId, @Valid @RequestBody CheckoutRequest request)
        throws StripeException {
        String url = billingService.createCheckoutUrl(businessId, request.planCode());
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/portal")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<Map<String, String>> createPortal(@TenantBusiness Long businessId) throws StripeException {
        String url = billingService.createPortalUrl(businessId);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/current")
    public ResponseEntity<SubscriptionDto> getCurrent(@TenantBusiness Long businessId) {
        Subscription sub = subscriptionService.getCurrent(businessId);
        return ResponseEntity.ok(
            new SubscriptionDto(
                sub.getPlan().getCode(),
                sub.getPlan().getName(),
                sub.getStatus().name(),
                sub.getCurrentPeriodEnd() != null ? sub.getCurrentPeriodEnd().toString() : null
            )
        );
    }

    public record CheckoutRequest(@NotBlank String planCode) {}

    public record SubscriptionDto(String planCode, String planName, String status, String currentPeriodEnd) {}
}
