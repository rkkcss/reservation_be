package hu.daniinc.reservation.web.rest;

import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.Invoice;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import hu.daniinc.reservation.service.SubscriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/stripe")
public class StripeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    private final String secret;
    private final SubscriptionService subscriptionService;

    public StripeWebhookController(@Value("${stripe.webhook-secret}") String secret, SubscriptionService subscriptionService) {
        this.secret = secret;
        this.subscriptionService = subscriptionService;
    }

    @PostMapping
    public ResponseEntity<String> handle(@RequestBody String payload, @RequestHeader("Stripe-Signature") String sig) {
        Event event;
        try {
            event = Webhook.constructEvent(payload, sig, secret);
        } catch (SignatureVerificationException e) {
            log.warn("Érvénytelen Stripe webhook aláírás");
            return ResponseEntity.badRequest().build();
        }

        try {
            StripeObject stripeObject = event
                .getDataObjectDeserializer()
                .getObject()
                .orElseGet(() -> {
                    try {
                        return event.getDataObjectDeserializer().deserializeUnsafe();
                    } catch (EventDataObjectDeserializationException e) {
                        throw new RuntimeException(e);
                    }
                });

            switch (event.getType()) {
                case "checkout.session.completed", "checkout.session.async_payment_succeeded" -> {
                    if (stripeObject instanceof Session session) {
                        subscriptionService.handleCheckoutCompleted(session);
                    }
                }
                case "customer.subscription.created", "customer.subscription.updated", "customer.subscription.deleted" -> {
                    if (stripeObject instanceof com.stripe.model.Subscription sub) {
                        subscriptionService.syncFromStripe(sub);
                    }
                }
                case "invoice.payment_failed" -> {
                    if (stripeObject instanceof Invoice invoice) {
                        subscriptionService.handlePaymentFailed(invoice);
                    }
                }
                default -> {}
            }
        } catch (Exception e) {
            log.error("Stripe webhook hiba: eventId={}, type={}", event.getId(), event.getType(), e);
            return ResponseEntity.internalServerError().build();
        }

        return ResponseEntity.ok("ok");
    }
}
