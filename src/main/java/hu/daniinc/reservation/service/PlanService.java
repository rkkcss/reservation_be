package hu.daniinc.reservation.service;

import hu.daniinc.reservation.domain.Plan;
import java.util.List;

public interface PlanService {
    List<Plan> findAllActive();
    Plan getByCode(String code);
    Plan getByStripePriceId(String stripePriceId);
}
