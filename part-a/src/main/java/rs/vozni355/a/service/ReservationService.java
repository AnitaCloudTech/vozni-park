package rs.vozni355.a.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.config.BusinessRules;
import rs.vozni355.a.config.LockMode;
import rs.vozni355.a.dao.ReservationDao;
import rs.vozni355.a.dao.ServiceRecordDao;
import rs.vozni355.a.dao.UserDao;
import rs.vozni355.a.dao.VehicleDao;
import rs.vozni355.a.db.TransactionRunner;
import rs.vozni355.a.dto.PageResponse;
import rs.vozni355.a.dto.ReservationRequest;
import rs.vozni355.a.dto.ReservationResponse;
import rs.vozni355.a.dto.ReturnRequest;
import rs.vozni355.a.exception.BadRequestException;
import rs.vozni355.a.exception.ConflictException;
import rs.vozni355.a.exception.ResourceNotFoundException;
import rs.vozni355.a.model.AppUser;
import rs.vozni355.a.model.Reservation;
import rs.vozni355.a.model.ReservationStatus;
import rs.vozni355.a.model.Vehicle;
import rs.vozni355.a.model.VehicleStatus;

/**
 * Reservations - this is where the "limited resource" lives: one vehicle can't be
 * booked twice for overlapping periods. How that is protected depends on LockMode.
 */
public class ReservationService {

    private final TransactionRunner tx;
    private final VehicleDao vehicleDao;
    private final UserDao userDao;
    private final ReservationDao reservationDao;
    private final ServiceRecordDao serviceRecordDao;
    private final BusinessRules rules;
    private final LockMode lockMode;
    private final long raceDelayMs;

    public ReservationService(TransactionRunner tx, VehicleDao vehicleDao, UserDao userDao,
                              ReservationDao reservationDao, ServiceRecordDao serviceRecordDao,
                              BusinessRules rules, LockMode lockMode, long raceDelayMs) {
        this.tx = tx;
        this.vehicleDao = vehicleDao;
        this.userDao = userDao;
        this.reservationDao = reservationDao;
        this.serviceRecordDao = serviceRecordDao;
        this.rules = rules;
        this.lockMode = lockMode;
        this.raceDelayMs = raceDelayMs;
    }

    public PageResponse<ReservationResponse> list(ReservationStatus status, Long vehicleId, Long userId,
                                                  int page, int size) {
        Checks.paging(page, size);
        return tx.readOnly(c -> {
            long total = reservationDao.count(c, status, vehicleId, userId);
            List<ReservationResponse> items = reservationDao
                    .findPage(c, status, vehicleId, userId, size, (long) page * size)
                    .stream().map(Mappers::reservation).toList();
            return PageResponse.of(items, page, size, total);
        });
    }

    public ReservationResponse get(long id) {
        return tx.readOnly(c -> Mappers.reservation(load(c, id)));
    }

    public ReservationResponse reserve(ReservationRequest request) {
        validatePeriod(request);

        return tx.inTransaction(c -> {
            // Order matters here, for two reasons:
            //  1. In the protected modes the user row is locked first. That serializes parallel
            //     reservations of the same user, so the "max 2 active" check below can't be raced.
            //     Lock order is always user -> vehicle, so two transactions can't wait on each other.
            //  2. With REPEATABLE READ, InnoDB takes the read snapshot at the first PLAIN select.
            //     The locking reads come first, so the snapshot is taken only after we hold the locks
            //     and the count queries below see everything the previous lock holder committed.
            AppUser user = loadUserForReservation(c, request.userId());
            Vehicle vehicle = loadVehicleForReservation(c, request.vehicleId());
            if (vehicle.status() != VehicleStatus.AVAILABLE) {
                throw new ConflictException("Vehicle " + vehicle.id() + " is not available (status "
                        + vehicle.status() + ")");
            }

            // c = 5 is odd -> max 2 active reservations per user
            if (reservationDao.countActiveByUser(c, user.id()) >= rules.maxActiveReservationsPerUser()) {
                throw new ConflictException("User " + user.username() + " already has "
                        + rules.maxActiveReservationsPerUser() + " active reservations");
            }

            if (reservationDao.countOverlapping(c, vehicle.id(), request.startAt(), request.endAt()) > 0) {
                throw new ConflictException("Vehicle " + vehicle.id() + " is already reserved in that period");
            }

            // the gap between "checked" and "written" - this is where the unprotected version breaks
            pauseForRace();

            if (lockMode != LockMode.NONE) {
                // Optimistic: whoever bumps the version first wins, everybody who read the same
                // version gets 0 rows and is rolled back. In pessimistic mode we already hold the
                // row lock, so this just records the time and always succeeds.
                // It is done BEFORE the insert on purpose: the insert takes a shared lock on the
                // vehicle row (foreign key check) and two of those + two updates = deadlock.
                int rows = vehicleDao.touchForReservation(c, vehicle.id(), vehicle.version(), LocalDateTime.now());
                if (rows == 0) {
                    throw new ConflictException("Vehicle " + vehicle.id()
                            + " was reserved by someone else at the same moment, please retry");
                }
            }

            BigDecimal price = Pricing.totalPrice(vehicle.dailyRate(), request.startAt(), request.endAt());
            long id = reservationDao.insert(c, vehicle.id(), user.id(), request.startAt(), request.endAt(),
                    price, LocalDateTime.now());
            return Mappers.reservation(load(c, id));
        });
    }

    public ReservationResponse cancel(long id) {
        return tx.inTransaction(c -> {
            Reservation r = load(c, id);
            if (r.status() != ReservationStatus.ACTIVE || reservationDao.cancel(c, id) == 0) {
                throw new ConflictException("Reservation " + id + " is " + r.status()
                        + ", only ACTIVE reservations can be cancelled");
            }
            return Mappers.reservation(load(c, id));
        });
    }

    /**
     * Vehicle comes back: store the odometer, close the reservation and, if the vehicle
     * crossed the service threshold, send it to service in the same transaction.
     */
    public ReservationResponse returnVehicle(long id, ReturnRequest request) {
        Checks.body(request);
        if (request.mileage() == null || request.mileage() < 0) {
            throw new BadRequestException("mileage: must be greater than or equal to 0");
        }
        int mileage = request.mileage();

        return tx.inTransaction(c -> {
            Reservation r = load(c, id);
            if (r.status() != ReservationStatus.ACTIVE) {
                throw new ConflictException("Reservation " + id + " is " + r.status()
                        + ", only ACTIVE reservations can be returned");
            }
            Vehicle v = vehicleDao.findById(c, r.vehicleId()).orElseThrow();
            if (mileage < v.mileage()) {
                throw new BadRequestException("mileage: can't be lower than the current odometer ("
                        + v.mileage() + " km)");
            }

            LocalDateTime now = LocalDateTime.now();
            if (reservationDao.complete(c, id, now, mileage) == 0) {
                throw new ConflictException("Reservation " + id + " was changed concurrently, please retry");
            }

            int kmSinceService = mileage - v.lastServiceMileage();
            boolean needsService = v.status() == VehicleStatus.AVAILABLE
                    && kmSinceService >= rules.serviceThresholdKm();
            VehicleStatus newStatus = needsService ? VehicleStatus.IN_SERVICE : v.status();

            if (vehicleDao.updateMileageAndStatus(c, v.id(), v.version(), mileage, newStatus) == 0) {
                throw new ConflictException("Vehicle " + v.id() + " was modified concurrently, please retry");
            }
            if (needsService) {
                serviceRecordDao.insert(c, v.id(), now, mileage, String.format(
                        "Automatic: %d km since last service (threshold %d km)",
                        kmSinceService, rules.serviceThresholdKm()));
            }
            return Mappers.reservation(load(c, id));
        });
    }

    private AppUser loadUserForReservation(Connection c, long userId) throws SQLException {
        Optional<AppUser> user = lockMode == LockMode.NONE
                ? userDao.findById(c, userId)
                : userDao.findByIdForUpdate(c, userId);
        return user.orElseThrow(() -> new ResourceNotFoundException("User " + userId + " not found"));
    }

    private Vehicle loadVehicleForReservation(Connection c, long vehicleId) throws SQLException {
        Optional<Vehicle> vehicle = switch (lockMode) {
            case PESSIMISTIC -> vehicleDao.findByIdForUpdate(c, vehicleId);
            case NONE, OPTIMISTIC -> vehicleDao.findById(c, vehicleId);
        };
        return vehicle.orElseThrow(() -> new ResourceNotFoundException("Vehicle " + vehicleId + " not found"));
    }

    private Reservation load(Connection c, long id) throws SQLException {
        return reservationDao.findById(c, id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation " + id + " not found"));
    }

    /** Checks that don't need the database, so we don't even borrow a connection for bad input. */
    private void validatePeriod(ReservationRequest r) {
        Checks.body(r);
        List<String> errors = new ArrayList<>();
        Checks.require(errors, "vehicleId", r.vehicleId());
        Checks.require(errors, "userId", r.userId());
        Checks.require(errors, "startAt", r.startAt());
        Checks.require(errors, "endAt", r.endAt());
        Checks.throwIfAny(errors);

        if (!r.endAt().isAfter(r.startAt())) {
            throw new BadRequestException("endAt must be after startAt");
        }
        if (r.startAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("startAt must be in the future");
        }
        if (Duration.between(r.startAt(), r.endAt()).compareTo(Duration.ofDays(rules.maxReservationDays())) > 0) {
            throw new BadRequestException("A reservation can last at most " + rules.maxReservationDays() + " days");
        }
    }

    private void pauseForRace() {
        if (raceDelayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(raceDelayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }
    }
}
