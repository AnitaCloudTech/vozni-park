package rs.vozni355.b.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.vozni355.b.config.AppProperties;
import rs.vozni355.b.config.LockMode;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.domain.Reservation;
import rs.vozni355.b.domain.ReservationStatus;
import rs.vozni355.b.domain.ServiceRecord;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleStatus;
import rs.vozni355.b.repository.ReservationRepository;
import rs.vozni355.b.repository.ReservationSpecs;
import rs.vozni355.b.repository.ServiceRecordRepository;
import rs.vozni355.b.repository.UserRepository;
import rs.vozni355.b.repository.VehicleRepository;
import rs.vozni355.b.web.dto.PageResponse;
import rs.vozni355.b.web.dto.ReservationRequest;
import rs.vozni355.b.web.dto.ReservationResponse;
import rs.vozni355.b.web.dto.ReturnRequest;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final AppProperties properties;

    public ReservationService(ReservationRepository reservationRepository, VehicleRepository vehicleRepository,
                              UserRepository userRepository, ServiceRecordRepository serviceRecordRepository,
                              AppProperties properties) {
        this.reservationRepository = reservationRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.properties = properties;
    }

    public PageResponse<ReservationResponse> list(ReservationStatus status, Long vehicleId, Long userId,
                                                  int page, int size) {
        var result = reservationRepository.findAll(ReservationSpecs.filter(status, vehicleId, userId),
                PageRequest.of(page, size, Sort.by("id")));
        return PageResponse.from(result, Mappers::reservation);
    }

    public ReservationResponse get(Long id) {
        return Mappers.reservation(load(id));
    }

    /**
     * The operation with the limited resource. Same steps as in Part A:
     * lock/read vehicle -> checks -> (pause) -> protect -> insert.
     */
    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        validatePeriod(request);
        AppProperties.Rules rules = properties.rules();

        // user first, then vehicle - same order and same reasons as in Part A's ReservationService:
        // the user lock protects "max 2 active", and the locking reads must come before any
        // plain select so the REPEATABLE READ snapshot is taken after we hold the locks
        AppUser user = loadUserForReservation(request.userId());
        Vehicle vehicle = loadVehicleForReservation(request.vehicleId());
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new ConflictException("Vehicle " + vehicle.getId() + " is not available (status "
                    + vehicle.getStatus() + ")");
        }

        if (reservationRepository.countByUserIdAndStatus(user.getId(), ReservationStatus.ACTIVE)
                >= rules.maxActiveReservationsPerUser()) {
            throw new ConflictException("User " + user.getUsername() + " already has "
                    + rules.maxActiveReservationsPerUser() + " active reservations");
        }

        if (reservationRepository.countOverlapping(vehicle.getId(), request.startAt(), request.endAt(),
                ReservationStatus.ACTIVE) > 0) {
            throw new ConflictException("Vehicle " + vehicle.getId() + " is already reserved in that period");
        }

        pauseForRace();

        if (properties.lockMode() != LockMode.NONE) {
            // Changing a field makes the entity dirty, so the flush runs
            //   update vehicles set ..., version=? where id=? and version=?
            // In optimistic mode the loser gets 0 rows -> ObjectOptimisticLockingFailureException -> 409.
            // Flushing here (before the insert) avoids the FK shared-lock deadlock described in Part A.
            vehicle.setLastReservedAt(LocalDateTime.now());
            vehicleRepository.saveAndFlush(vehicle);
        }

        BigDecimal price = Pricing.totalPrice(vehicle.getDailyRate(), request.startAt(), request.endAt());
        Reservation saved = reservationRepository.save(
                new Reservation(vehicle, user, request.startAt(), request.endAt(), price));
        return Mappers.reservation(saved);
    }

    @Transactional
    public ReservationResponse cancel(Long id) {
        Reservation r = load(id);
        if (r.getStatus() != ReservationStatus.ACTIVE) {
            throw new ConflictException("Reservation " + id + " is " + r.getStatus()
                    + ", only ACTIVE reservations can be cancelled");
        }
        r.cancel();
        return Mappers.reservation(r);
    }

    @Transactional
    public ReservationResponse returnVehicle(Long id, ReturnRequest request) {
        Reservation r = load(id);
        if (r.getStatus() != ReservationStatus.ACTIVE) {
            throw new ConflictException("Reservation " + id + " is " + r.getStatus()
                    + ", only ACTIVE reservations can be returned");
        }
        Vehicle v = r.getVehicle();
        int mileage = request.mileage();
        if (mileage < v.getMileage()) {
            throw new BadRequestException("mileage: can't be lower than the current odometer ("
                    + v.getMileage() + " km)");
        }

        LocalDateTime now = LocalDateTime.now();
        r.complete(now, mileage);
        v.setMileage(mileage);

        int threshold = properties.rules().serviceThresholdKm();
        int kmSinceService = v.kmSinceService();
        if (v.getStatus() == VehicleStatus.AVAILABLE && kmSinceService >= threshold) {
            v.setStatus(VehicleStatus.IN_SERVICE);
            serviceRecordRepository.save(new ServiceRecord(v, now, mileage, String.format(
                    "Automatic: %d km since last service (threshold %d km)", kmSinceService, threshold)));
        }
        // no explicit save: r and v are managed, the commit flushes both UPDATEs
        return Mappers.reservation(r);
    }

    private AppUser loadUserForReservation(Long userId) {
        var user = properties.lockMode() == LockMode.NONE
                ? userRepository.findById(userId)
                : userRepository.findByIdForUpdate(userId);
        return user.orElseThrow(() -> new ResourceNotFoundException("User " + userId + " not found"));
    }

    private Vehicle loadVehicleForReservation(Long vehicleId) {
        var vehicle = switch (properties.lockMode()) {
            case PESSIMISTIC -> vehicleRepository.findByIdForUpdate(vehicleId);
            case NONE, OPTIMISTIC -> vehicleRepository.findById(vehicleId);
        };
        return vehicle.orElseThrow(() -> new ResourceNotFoundException("Vehicle " + vehicleId + " not found"));
    }

    private Reservation load(Long id) {
        return reservationRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation " + id + " not found"));
    }

    private void validatePeriod(ReservationRequest r) {
        if (!r.endAt().isAfter(r.startAt())) {
            throw new BadRequestException("endAt must be after startAt");
        }
        if (r.startAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("startAt must be in the future");
        }
        int maxDays = properties.rules().maxReservationDays();
        if (Duration.between(r.startAt(), r.endAt()).compareTo(Duration.ofDays(maxDays)) > 0) {
            throw new BadRequestException("A reservation can last at most " + maxDays + " days");
        }
    }

    private void pauseForRace() {
        long delay = properties.raceDelayMs();
        if (delay <= 0) {
            return;
        }
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }
    }
}
