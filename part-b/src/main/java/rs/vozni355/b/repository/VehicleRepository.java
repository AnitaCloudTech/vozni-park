package rs.vozni355.b.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleStatus;

public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

    // derived queries
    boolean existsByRegistration(String registration);

    boolean existsByRegistrationAndIdNot(String registration, Long id);

    long countByStatusNot(VehicleStatus status);

    /**
     * Locks all vehicles that count toward the fleet capacity (and, under REPEATABLE READ,
     * the gaps between them), so parallel "add vehicle" requests are checked one at a time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.status <> :status")
    List<Vehicle> lockAllByStatusNot(@Param("status") VehicleStatus status);

    /** Hibernate turns this into "select ... from vehicles where id=? for update". */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.id = :id")
    Optional<Vehicle> findByIdForUpdate(@Param("id") Long id);
}
