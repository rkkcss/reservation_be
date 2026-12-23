package hu.daniinc.reservation.service;

import com.stripe.model.Invoice;
import com.stripe.model.checkout.Session;
import hu.daniinc.reservation.domain.Business;
import hu.daniinc.reservation.domain.Subscription;

public interface SubscriptionService {
    /** Regisztrációkor hívd: FREE előfizetést ad az új businessnek. */
    Subscription createFreeSubscription(Business business);

    /** A business aktuális, jogosító előfizetése (fizetős, vagy ha nincs, a FREE). */
    Subscription getCurrent(Long businessId);

    /** Stripe webhook: a Stripe állapotának átvezetése az adatbázisba. */
    void syncFromStripe(com.stripe.model.Subscription stripeSubscription);

    void handleCheckoutCompleted(Session session) throws com.stripe.exception.StripeException;

    void handlePaymentFailed(Invoice invoice);

    void reconcileFromStripe(Long businessId) throws com.stripe.exception.StripeException;
}
