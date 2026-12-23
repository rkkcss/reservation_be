package hu.daniinc.reservation.repository;

import hu.daniinc.reservation.domain.BusinessEmployee;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BusinessEmployeeRepository extends JpaRepository<BusinessEmployee, Long>, JpaSpecificationExecutor<BusinessEmployee> {
    @Query("select be from BusinessEmployee be where be.business.id = ?1 and be.user.login = ?#{authentication.name}")
    Optional<BusinessEmployee> findByUserLoginAndBusinessId(Long businessId);

    @Query(
        """
        select be from BusinessEmployee be
        left join fetch be.business b
        left join fetch b.owner o
        where be.user.login = :login
        and be.status not in (
            hu.daniinc.reservation.domain.enumeration.BasicEntityStatus.INACTIVE,
            hu.daniinc.reservation.domain.enumeration.BasicEntityStatus.DELETED
        )
        """
    )
    Set<BusinessEmployee> findAllByUserLogin(@Param("login") String login);

    @Query(
        "select be from BusinessEmployee be " +
        "where be.business.id = :businessId " +
        "and be.business.owner.login = ?#{authentication.name}" +
        "and (LOWER(be.user.firstName) LIKE LOWER(CONCAT('%', :search, '%')) " +
        "or LOWER(be.user.lastName) LIKE LOWER(CONCAT('%', :search, '%')))"
    )
    Set<BusinessEmployee> searchByNameAndBusinessId(Long businessId, String search);

    @Query("select be from BusinessEmployee be where be.business.id = :businessId")
    Page<BusinessEmployee> findAllByBusinessId(Long businessId, Pageable pageable);

    @Query(
        "select count(be) from BusinessEmployee be where be.business.id = :businessId " +
        "and be.status <> 'DELETED' and be.status <> 'INACTIVE'"
    )
    long countActiveByBusinessId(@Param("businessId") Long businessId);

    //find business Employee by business Id and employee (user) id
    @Query("select be from BusinessEmployee be where be.business.id = :businessId and be.user.id = :employeeId")
    Optional<BusinessEmployee> findByBusinessIdAndEmployeeId(Long businessId, Long employeeId);

    @Query("select be from BusinessEmployee be where be.business.id = :businessId and be.id = :employeeId")
    Optional<BusinessEmployee> findByBusinessIdAndBusinessEmployeeId(
        @Param("businessId") Long businessId,
        @Param("employeeId") Long employeeId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select be from BusinessEmployee be where be.business.id = :businessId and be.id = :employeeId")
    Optional<BusinessEmployee> findByBusinessIdAndBusinessEmployeeIdForUpdate(
        @Param("businessId") Long businessId,
        @Param("employeeId") Long employeeId
    );

    @Query(
        "select be from BusinessEmployee be where be.business.id = :businessId " +
        "AND be.status <> 'DELETED' " +
        "AND be.status <> 'INACTIVE'"
    )
    List<BusinessEmployee> findAllPublicByBusinessId(Long businessId);

    @Query("select be from BusinessEmployee be where be.id = :employeeId")
    Optional<BusinessEmployee> findByEmployeeId(@Param("employeeId") Long employeeId);
}
