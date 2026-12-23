package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.Plan;
import hu.daniinc.reservation.repository.PlanRepository;
import hu.daniinc.reservation.service.PlanService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepository;

    public PlanServiceImpl(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Override
    public List<Plan> findAllActive() {
        return planRepository.findAll().stream().filter(Plan::isActive).toList();
    }

    @Override
    public Plan getByCode(String code) {
        String resolvedCode = "PRO_MONTHLY".equals(code) ? "MEDIUM_MONTHLY" : code;
        return planRepository
            .findByCode(resolvedCode)
            .orElseThrow(() -> new IllegalArgumentException("Ismeretlen csomag: " + code));
    }

    @Override
    public Plan getByStripePriceId(String stripePriceId) {
        return planRepository
            .findByStripePriceId(stripePriceId)
            .orElseThrow(() -> new IllegalStateException("Nincs csomag ehhez a Stripe price-hoz: " + stripePriceId));
    }
}
