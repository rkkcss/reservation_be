package hu.daniinc.reservation.repository;

import hu.daniinc.reservation.domain.Subscription;
import hu.daniinc.reservation.domain.enumeration.SubscriptionStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);

    @Query(
        """
        select s from Subscription s join fetch s.plan
        where s.business.id = :businessId and s.status in :statuses
        order by s.createdAt desc
        """
    )
    List<Subscription> findCurrent(@Param("businessId") Long businessId, @Param("statuses") Collection<SubscriptionStatus> statuses);
}
