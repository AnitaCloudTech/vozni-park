package rs.vozni355.b.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.vozni355.b.domain.ServiceRecord;

public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Long> {

    Page<ServiceRecord> findByVehicleId(Long vehicleId, Pageable pageable);

    Optional<ServiceRecord> findFirstByVehicleIdAndClosedAtIsNullOrderByOpenedAtDesc(Long vehicleId);

    boolean existsByVehicleId(Long vehicleId);
}
