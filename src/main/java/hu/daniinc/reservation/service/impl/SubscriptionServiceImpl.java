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
import com.stripe.param.SubscriptionListParams;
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
        Subscription existing = subscriptionRepository
            .findCurrent(
                business.getId(),
                List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.TRIALING, SubscriptionStatus.PAST_DUE)
            )
            .stream()
            .findFirst()
            .orElse(null);
        if (existing != null) {
            return existing;
        }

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
    @Transactional
    public Subscription getCurrent(Long businessId) {
        Subscription current = subscriptionRepository
            .findCurrent(businessId, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.TRIALING, SubscriptionStatus.PAST_DUE))
            .stream()
            .findFirst()
            .orElse(null);

        if (current != null) {
            return current;
        }

        Business business = businessRepository.findById(businessId)
            .orElseThrow(() -> new IllegalStateException("Ismeretlen business: " + businessId));
        return createFreeSubscription(business);
    }

    @Override
    public void handleCheckoutCompleted(Session session) throws com.stripe.exception.StripeException {
        if (session.getClientReferenceId() == null || session.getCustomer() == null) {
            return;
        }
        Long businessId = Long.parseLong(session.getClientReferenceId());
        Business business = businessRepository.findById(businessId).orElse(null);
        if (business == null) {
            return;
        }
        if (business.getStripeCustomerId() == null) {
            business.setStripeCustomerId(session.getCustomer());
            businessRepository.save(business);
        }

        if (session.getSubscription() != null) {
            com.stripe.model.Subscription stripeSubscription =
                com.stripe.model.Subscription.retrieve(session.getSubscription());
            syncFromStripe(stripeSubscription);
        }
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
            localSub.setCancelAtPeriodEnd(false);
            localSub.setCurrentPeriodEnd(null);
        } else {
            String priceId = stripeSub.getItems().getData().get(0).getPrice().getId();
            Plan plan = planRepository
                .findByStripePriceId(priceId)
                .orElseThrow(() -> new IllegalStateException("Ismeretlen Stripe priceId: " + priceId));

            localSub.setPlan(plan);
            localSub.setStatus(mappedStatus);
            localSub.setStripeSubscriptionId(stripeSub.getId());
            localSub.setCancelAtPeriodEnd(stripeSub.getCancelAtPeriodEnd() != null && stripeSub.getCancelAtPeriodEnd());
            if (stripeSub.getItems() != null && !stripeSub.getItems().getData().isEmpty()) {
                Long periodEnd = stripeSub.getItems().getData().get(0).getCurrentPeriodEnd();
                if (periodEnd != null) {
                    localSub.setCurrentPeriodEnd(Instant.ofEpochSecond(periodEnd));
                }
            }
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

    @Override
    public void reconcileFromStripe(Long businessId) throws com.stripe.exception.StripeException {
        Business business = businessRepository.findById(businessId)
            .orElseThrow(() -> new IllegalStateException("Ismeretlen business: " + businessId));
        if (business.getStripeCustomerId() == null) {
            return;
        }

        SubscriptionListParams params = SubscriptionListParams.builder()
            .setCustomer(business.getStripeCustomerId())
            .setStatus(SubscriptionListParams.Status.ALL)
            .setLimit(100L)
            .build();
        java.util.List<com.stripe.model.Subscription> subscriptions =
            com.stripe.model.Subscription.list(params).getData();

        com.stripe.model.Subscription activeSubscription = subscriptions.stream()
            .filter(subscription -> !"canceled".equals(subscription.getStatus()))
            .findFirst()
            .orElse(null);
        if (activeSubscription != null) {
            syncFromStripe(activeSubscription);
        } else if (!subscriptions.isEmpty()) {
            syncFromStripe(subscriptions.get(0));
        } else {
            Subscription free = createFreeSubscription(business);
            subscriptionRepository.save(free);
        }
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
