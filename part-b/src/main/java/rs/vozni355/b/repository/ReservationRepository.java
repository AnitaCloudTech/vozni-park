package rs.vozni355.b.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.vozni355.b.domain.Reservation;
import rs.vozni355.b.domain.ReservationStatus;

public interface ReservationRepository extends JpaRepository<Reservation, Long>, JpaSpecificationExecutor<Reservation> {

    /** Same overlap rule as the hand written query in Part A. */
    @Query("""
            select count(r) from Reservation r
             where r.vehicle.id = :vehicleId
               and r.status = :status
               and r.startAt < :endAt
               and r.endAt > :startAt
            """)
    long countOverlapping(@Param("vehicleId") Long vehicleId,
                          @Param("startAt") LocalDateTime startAt,
                          @Param("endAt") LocalDateTime endAt,
                          @Param("status") ReservationStatus status);

    long countByUserIdAndStatus(Long userId, ReservationStatus status);

    boolean existsByVehicleId(Long vehicleId);

    boolean existsByVehicleIdAndStatus(Long vehicleId, ReservationStatus status);

    /** Single reservation with vehicle and user in one SELECT. */
    @Query("select r from Reservation r join fetch r.vehicle join fetch r.user where r.id = :id")
    Optional<Reservation> findDetailedById(@Param("id") Long id);

    /**
     * The list endpoint. Without the entity graph Hibernate would run 1 query for the page
     * and then one more per row for vehicle and user as soon as the DTO touches them (N+1).
     * With it, vehicle and user come in the same SELECT via left joins.
     */
    @Override
    @EntityGraph(attributePaths = {"vehicle", "user"})
    Page<Reservation> findAll(Specification<Reservation> spec, Pageable pageable);
}
