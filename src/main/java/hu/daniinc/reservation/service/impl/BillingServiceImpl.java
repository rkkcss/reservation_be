package hu.daniinc.reservation.service.impl;

import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.Price;
import com.stripe.model.PriceCollection;
import com.stripe.model.checkout.Session;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.PriceListParams;
import com.stripe.param.checkout.SessionCreateParams;
import hu.daniinc.reservation.domain.Business;
import hu.daniinc.reservation.domain.Plan;
import hu.daniinc.reservation.repository.BusinessRepository;
import hu.daniinc.reservation.repository.PlanRepository;
import hu.daniinc.reservation.service.BillingService;
import hu.daniinc.reservation.service.PlanService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BillingServiceImpl implements BillingService {

    private final BusinessRepository businessRepository;
    private final PlanService planService;
    private final PlanRepository planRepository;

    @Value("${stripe.app-url}")
    private String appUrl;

    public BillingServiceImpl(BusinessRepository businessRepository, PlanService planService, PlanRepository planRepository) {
        this.businessRepository = businessRepository;
        this.planService = planService;
        this.planRepository = planRepository;
    }

    @Override
    public String createCheckoutUrl(Long businessId, String planCode) throws StripeException {
        Business business = businessRepository.findById(businessId).orElseThrow();
        Plan plan = planService.getByCode(planCode);

        if (!plan.isActive()) {
            throw new IllegalArgumentException("Ez a csomag nem választható.");
        }

        String stripePriceId = resolveStripePriceId(plan);
        plan.setStripePriceId(stripePriceId);
        planRepository.save(plan);

        SessionCreateParams params = SessionCreateParams.builder()
            .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
            .setCustomer(ensureCustomer(business))
            .setClientReferenceId(business.getId().toString())
            .setSuccessUrl(appUrl + "/billing/success")
            .setCancelUrl(appUrl + "/billing/cancel")
            .addLineItem(SessionCreateParams.LineItem.builder().setPrice(stripePriceId).setQuantity(1L).build())
            .build();

        return Session.create(params).getUrl();
    }

    @Override
    public String createPortalUrl(Long businessId) throws StripeException {
        Business business = businessRepository.findById(businessId).orElseThrow();
        if (business.getStripeCustomerId() == null) {
            throw new IllegalStateException("A business még nem fizetős ügyfél.");
        }

        var params = com.stripe.param.billingportal.SessionCreateParams.builder()
            .setCustomer(business.getStripeCustomerId())
            .setReturnUrl(appUrl + "/settings/billing")
            .build();

        return com.stripe.model.billingportal.Session.create(params).getUrl();
    }

    private String ensureCustomer(Business business) throws StripeException {
        if (business.getStripeCustomerId() != null) {
            return business.getStripeCustomerId();
        }
        Customer customer = Customer.create(
            CustomerCreateParams.builder()
                .setEmail(business.getOwner().getEmail())
                .setName(business.getName())
                .putMetadata("businessId", business.getId().toString())
                .build()
        );
        business.setStripeCustomerId(customer.getId());
        businessRepository.save(business);
        return customer.getId();
    }

    private String resolveStripePriceId(Plan plan) throws StripeException {
        String configuredId = plan.getStripePriceId();
        if (configuredId == null || configuredId.isBlank()) {
            throw new IllegalArgumentException("Ehhez a csomaghoz nincs beállítva Stripe ár.");
        }
        if (configuredId.startsWith("price_")) {
            return configuredId;
        }
        if (!configuredId.startsWith("prod_")) {
            throw new IllegalArgumentException("Érvénytelen Stripe ár vagy termék ID: " + configuredId);
        }

        PriceListParams params = PriceListParams.builder()
            .setProduct(configuredId)
            .setActive(true)
            .setLimit(10L)
            .build();
        PriceCollection prices = Price.list(params);
        java.util.List<Price> recurringPrices = prices.getData().stream()
            .filter(price -> price.getRecurring() != null)
            .toList();
        if (recurringPrices.size() != 1) {
            throw new IllegalArgumentException(
                "Ehhez a Stripe termékhez nem egyértelműen egy aktív ismétlődő ár tartozik."
            );
        }
        return recurringPrices.get(0).getId();
    }
}
