package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.Plan;
import hu.daniinc.reservation.repository.BusinessEmployeeRepository;
import hu.daniinc.reservation.service.PlanLimitService;
import hu.daniinc.reservation.service.SubscriptionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanLimitServiceImpl implements PlanLimitService {

    private final SubscriptionService subscriptionService;
    private final BusinessEmployeeRepository businessEmployeeRepository;

    public PlanLimitServiceImpl(
        SubscriptionService subscriptionService,
        BusinessEmployeeRepository businessEmployeeRepository
    ) {
        this.subscriptionService = subscriptionService;
        this.businessEmployeeRepository = businessEmployeeRepository;
    }

    @Override
    public boolean hasSmsReminders(Long businessId) {
        return subscriptionService.getCurrent(businessId).getPlan().isSmsReminders();
    }

    @Override
    public boolean canAddProvider(Long businessId) {
        Plan plan = subscriptionService.getCurrent(businessId).getPlan();
        int limit = plan.getMaxProviders();
        return limit == 0 || businessEmployeeRepository.countActiveByBusinessId(businessId) < limit;
    }

}
