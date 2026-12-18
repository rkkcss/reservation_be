package hu.daniinc.reservation.web.rest;

import com.stripe.exception.StripeException;
import hu.daniinc.reservation.domain.Subscription;
import hu.daniinc.reservation.security.annotation.TenantBusiness;
import hu.daniinc.reservation.service.BillingService;
import hu.daniinc.reservation.service.SubscriptionService;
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
    public ResponseEntity createCheckout(@RequestBody CheckoutRequest request) throws StripeException {
        String url = billingService.createCheckoutUrl(request.businessId(), request.planCode());
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/portal")
    public ResponseEntity createPortal(@RequestBody PortalRequest request) throws StripeException {
        String url = billingService.createPortalUrl(request.businessId());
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

    public record CheckoutRequest(Long businessId, String planCode) {}

    public record PortalRequest(Long businessId) {}

    public record SubscriptionDto(String planCode, String planName, String status, String currentPeriodEnd) {}
}
