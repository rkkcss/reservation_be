package hu.daniinc.reservation.service.impl;

import com.stripe.model.Invoice;
import com.stripe.model.checkout.Session;
import hu.daniinc.reservation.domain.Business;
import hu.daniinc.reservation.domain.Plan;
import hu.daniinc.reservation.domain.Subscription;
import hu.daniinc.reservation.domain.enumeration.SubscriptionStatus;
import hu.daniinc.reservation.repository.BusinessRepository;
import hu.daniinc.reservation.repository.PlanRepository;
import hu.daniinc.reservation.repository.SubscriptionRepository;
import hu.daniinc.reservation.service.SubscriptionService;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final BusinessRepository businessRepository;
    private final PlanRepository planRepository;

    public SubscriptionServiceImpl(
        SubscriptionRepository subscriptionRepository,
        BusinessRepository businessRepository,
        PlanRepository planRepository
    ) {
        this.subscriptionRepository = subscriptionRepository;
        this.businessRepository = businessRepository;
        this.planRepository = planRepository;
    }

    @Override
    public Subscription createFreeSubscription(Business business) {
        Plan freePlan = planRepository
            .findByCode("FREE")
            .orElseThrow(() -> new IllegalStateException("Hiányzik a FREE alapcsomag az adatbázisból."));

        Subscription sub = new Subscription();
        sub.setBusiness(business);
        sub.setPlan(freePlan);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        return subscriptionRepository.save(sub);
    }

    @Override
    @Transactional(readOnly = true)
    public Subscription getCurrent(Long businessId) {
        return subscriptionRepository
            .findCurrent(businessId, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.TRIALING, SubscriptionStatus.PAST_DUE))
            .stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Nincs előfizetés a businesshez: " + businessId));
    }

    @Override
    public void handleCheckoutCompleted(Session session) {
        if (session.getClientReferenceId() == null || session.getCustomer() == null) {
            return;
        }
        Long businessId = Long.parseLong(session.getClientReferenceId());
        businessRepository
            .findById(businessId)
            .ifPresent(business -> {
                if (business.getStripeCustomerId() == null) {
                    business.setStripeCustomerId(session.getCustomer());
                    businessRepository.save(business);
                }
            });
    }

    @Override
    public void syncFromStripe(com.stripe.model.Subscription stripeSub) {
        Business business = businessRepository
            .findByStripeCustomerId(stripeSub.getCustomer())
            .orElseThrow(() -> new IllegalStateException("Ismeretlen Stripe customer: " + stripeSub.getCustomer()));

        Subscription localSub = subscriptionRepository
            .findByStripeSubscriptionId(stripeSub.getId())
            .orElseGet(() ->
                subscriptionRepository
                    .findCurrent(
                        business.getId(),
                        List.of(
                            SubscriptionStatus.ACTIVE,
                            SubscriptionStatus.TRIALING,
                            SubscriptionStatus.PAST_DUE,
                            SubscriptionStatus.CANCELED
                        )
                    )
                    .stream()
                    .findFirst()
                    .orElseGet(() -> {
                        Subscription s = new Subscription();
                        s.setBusiness(business);
                        return s;
                    })
            );

        SubscriptionStatus mappedStatus = mapStripeStatus(stripeSub.getStatus());

        if (mappedStatus == SubscriptionStatus.CANCELED) {
            Plan freePlan = planRepository.findByCode("FREE").orElseThrow();
            localSub.setPlan(freePlan);
            localSub.setStatus(SubscriptionStatus.ACTIVE);
            localSub.setStripeSubscriptionId(null);
        } else {
            String priceId = stripeSub.getItems().getData().get(0).getPrice().getId();
            Plan plan = planRepository
                .findByStripePriceId(priceId)
                .orElseThrow(() -> new IllegalStateException("Ismeretlen Stripe priceId: " + priceId));

            localSub.setPlan(plan);
            localSub.setStatus(mappedStatus);
            localSub.setStripeSubscriptionId(stripeSub.getId());
        }

        subscriptionRepository.save(localSub);
    }

    @Override
    public void handlePaymentFailed(Invoice invoice) {
        String subscriptionId = extractSubscriptionId(invoice);
        if (subscriptionId == null) {
            return;
        }
        subscriptionRepository
            .findByStripeSubscriptionId(subscriptionId)
            .ifPresent(sub -> {
                sub.setStatus(SubscriptionStatus.PAST_DUE);
                subscriptionRepository.save(sub);
            });
    }

    private String extractSubscriptionId(Invoice invoice) {
        if (invoice == null || invoice.getParent() == null) {
            return null;
        }
        var subDetails = invoice.getParent().getSubscriptionDetails();
        return subDetails != null ? subDetails.getSubscription() : null;
    }

    private SubscriptionStatus mapStripeStatus(String status) {
        return switch (status) {
            case "active" -> SubscriptionStatus.ACTIVE;
            case "trialing" -> SubscriptionStatus.TRIALING;
            case "past_due", "unpaid" -> SubscriptionStatus.PAST_DUE;
            default -> SubscriptionStatus.CANCELED;
        };
    }
}
