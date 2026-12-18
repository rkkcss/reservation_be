package hu.daniinc.reservation.service;

import com.stripe.exception.StripeException;

public interface BillingService {
    String createCheckoutUrl(Long businessId, String planCode) throws StripeException;
    String createPortalUrl(Long businessId) throws StripeException;
}
