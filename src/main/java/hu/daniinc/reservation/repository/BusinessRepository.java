package hu.daniinc.reservation.repository;

import hu.daniinc.reservation.domain.Business;
import hu.daniinc.reservation.domain.enumeration.OnboardingSteps;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Business entity.
 */
@SuppressWarnings("unused")
@Repository
public interface BusinessRepository extends JpaRepository<Business, Long> {
    @Query("SELECT b FROM Business b WHERE b.owner.login = ?#{authentication.name} AND b.id = :businessId")
    Optional<Business> getByLoggedInUserAndBusinessId(Long businessId);

    @Query(
        "SELECT b " +
        "FROM Business b " +
        "JOIN b.businessEmployees be " +
        "WHERE b.id = :businessId " +
        "AND be.user.login = ?#{authentication.name}"
    )
    Optional<Business> findBusinessByLoginAndBusinessId(@Param(value = "businessId") Long businessId);

    boolean existsBySlug(String slug);

    @Query("SELECT b FROM Business b WHERE LOWER(b.slug) = LOWER(:slug)")
    Optional<Business> findBySlugIgnoreCase(@Param("slug") String slug);

    @Query("select b from Business b where lower(b.customDomain) = lower(:domain) ")
    Optional<Business> findByCustomDomainIgnoreCase(@Param("domain") String domain);

    Optional<Business> findByStripeCustomerId(String customerId);
}
