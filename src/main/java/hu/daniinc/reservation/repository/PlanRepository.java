package hu.daniinc.reservation.repository;

import hu.daniinc.reservation.domain.Plan;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<Plan, Long> {
    Optional<Plan> findByCode(String code);
    Optional<Plan> findByStripePriceId(String priceId);
}
