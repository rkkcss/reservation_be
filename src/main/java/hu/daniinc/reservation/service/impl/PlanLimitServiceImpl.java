package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.Plan;
import hu.daniinc.reservation.service.PlanLimitService;
import hu.daniinc.reservation.service.SubscriptionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanLimitServiceImpl implements PlanLimitService {

    private final SubscriptionService subscriptionService;

    public PlanLimitServiceImpl(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @Override
    public boolean hasSmsReminders(Long businessId) {
        return subscriptionService.getCurrent(businessId).getPlan().isSmsReminders();
    }
}
