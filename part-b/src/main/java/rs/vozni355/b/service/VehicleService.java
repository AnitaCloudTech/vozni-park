package rs.vozni355.b.service;

import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.vozni355.b.config.AppProperties;
import rs.vozni355.b.domain.ReservationStatus;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;
import rs.vozni355.b.repository.ReservationRepository;
import rs.vozni355.b.repository.ServiceRecordRepository;
import rs.vozni355.b.repository.VehicleRepository;
import rs.vozni355.b.repository.VehicleSpecs;
import rs.vozni355.b.web.dto.PageResponse;
import rs.vozni355.b.web.dto.ServiceRecordResponse;
import rs.vozni355.b.web.dto.VehicleRequest;
import rs.vozni355.b.web.dto.VehicleResponse;

/**
 * Same rules as VehicleService in Part A. The difference: no connection handling,
 * no UPDATE statements - @Transactional opens/commits, dirty checking writes the changes,
 * and @Version adds the version check to every UPDATE.
 */
@Service
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ReservationRepository reservationRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final AppProperties.Rules rules;

    public VehicleService(VehicleRepository vehicleRepository, ReservationRepository reservationRepository,
                          ServiceRecordRepository serviceRecordRepository, AppProperties properties) {
        this.vehicleRepository = vehicleRepository;
        this.reservationRepository = reservationRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.rules = properties.rules();
    }

    public PageResponse<VehicleResponse> list(VehicleStatus status, VehicleCategory category, int page, int size) {
        var result = vehicleRepository.findAll(VehicleSpecs.filter(status, category),
                PageRequest.of(page, size, Sort.by("id")));
        return PageResponse.from(result, v -> Mappers.vehicle(v, rules));
    }

    public VehicleResponse get(Long id) {
        return Mappers.vehicle(load(id), rules);
    }

    @Transactional
    public VehicleResponse create(VehicleRequest r) {
        if (vehicleRepository.existsByRegistration(r.registration())) {
            throw new ConflictException("Registration " + r.registration() + " already exists");
        }
        // locking read instead of countByStatusNot, see VehicleRepository.lockAllByStatusNot
        if (vehicleRepository.lockAllByStatusNot(VehicleStatus.RETIRED).size() >= rules.fleetCapacity()) {
            throw new ConflictException("Fleet capacity of " + rules.fleetCapacity() + " vehicles is reached");
        }
        int mileage = r.initialMileage() == null ? 0 : r.initialMileage();
        Vehicle saved = vehicleRepository.save(new Vehicle(r.registration(), r.make(), r.model(),
                r.productionYear(), r.category(), r.dailyRate(), mileage));
        return Mappers.vehicle(saved, rules);
    }

    @Transactional
    public VehicleResponse update(Long id, VehicleRequest r) {
        Vehicle v = load(id);
        if (vehicleRepository.existsByRegistrationAndIdNot(r.registration(), id)) {
            throw new ConflictException("Registration " + r.registration() + " already exists");
        }
        v.setRegistration(r.registration());
        v.setMake(r.make());
        v.setModel(r.model());
        v.setProductionYear(r.productionYear());
        v.setCategory(r.category());
        v.setDailyRate(r.dailyRate());
        // flush now so the response already carries the new version number
        vehicleRepository.flush();
        return Mappers.vehicle(v, rules);
    }

    /** Vehicles with history are retired (soft delete), unused ones are really deleted. */
    @Transactional
    public void delete(Long id) {
        Vehicle v = load(id);
        if (reservationRepository.existsByVehicleIdAndStatus(id, ReservationStatus.ACTIVE)) {
            throw new ConflictException("Vehicle " + id + " has active reservations and can't be removed");
        }
        boolean hasHistory = reservationRepository.existsByVehicleId(id) || serviceRecordRepository.existsByVehicleId(id);
        if (hasHistory) {
            v.setStatus(VehicleStatus.RETIRED);
        } else {
            vehicleRepository.delete(v);
        }
    }

    public PageResponse<ServiceRecordResponse> services(Long vehicleId, int page, int size) {
        load(vehicleId);
        var result = serviceRecordRepository.findByVehicleId(vehicleId, PageRequest.of(page, size, Sort.by("id")));
        return PageResponse.from(result, Mappers::serviceRecord);
    }

    @Transactional
    public VehicleResponse completeService(Long id) {
        Vehicle v = load(id);
        if (v.getStatus() != VehicleStatus.IN_SERVICE) {
            throw new ConflictException("Vehicle " + id + " is not in service (status " + v.getStatus() + ")");
        }
        serviceRecordRepository.findFirstByVehicleIdAndClosedAtIsNullOrderByOpenedAtDesc(id)
                .ifPresent(record -> record.close(LocalDateTime.now()));
        v.markServiced();
        vehicleRepository.flush();
        return Mappers.vehicle(v, rules);
    }

    private Vehicle load(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle " + id + " not found"));
    }
}
