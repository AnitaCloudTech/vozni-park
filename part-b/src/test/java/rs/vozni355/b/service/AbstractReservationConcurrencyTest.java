package rs.vozni355.b.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.domain.ReservationStatus;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.repository.ReservationRepository;
import rs.vozni355.b.repository.UserRepository;
import rs.vozni355.b.repository.VehicleRepository;
import rs.vozni355.b.web.dto.ReservationRequest;

/**
 * Integration test of the key operation: many threads try to book the same vehicle
 * for the same period at once, exactly one may win. Subclasses pick the lock mode.
 */
@SpringBootTest
@ActiveProfiles("test")
abstract class AbstractReservationConcurrencyTest {

    private static final int THREADS = 20;

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ReservationRepository reservationRepository;

    @Test
    void onlyOneOfManyParallelReservationsSucceeds() throws Exception {
        String tag = getClass().getSimpleName().substring(0, 4) + System.nanoTime() % 100_000;
        Vehicle vehicle = vehicleRepository.save(new Vehicle("IT-355-" + tag, "Fiat", "Tipo", 2024,
                VehicleCategory.CAR, new BigDecimal("4000.00"), 0));
        List<AppUser> users = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            users.add(userRepository.save(new AppUser("it355_" + tag + "_" + i, "Concurrency test 355/2026")));
        }
        LocalDateTime start = LocalDateTime.now().plusDays(90).truncatedTo(ChronoUnit.HOURS);
        LocalDateTime end = start.plusDays(2);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (AppUser user : users) {
            results.add(pool.submit(() -> {
                go.await();
                try {
                    reservationService.reserve(new ReservationRequest(vehicle.getId(), user.getId(), start, end));
                    return true;
                } catch (ConflictException | OptimisticLockingFailureException | PessimisticLockingFailureException e) {
                    return false;
                }
            }));
        }
        go.countDown();

        int successes = 0;
        for (Future<Boolean> f : results) {
            if (f.get(60, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdown();

        assertThat(successes).isEqualTo(1);
        assertThat(reservationRepository.countOverlapping(vehicle.getId(), start, end, ReservationStatus.ACTIVE))
                .isEqualTo(1);
    }

    /**
     * Same user, five DIFFERENT vehicles, all at once. No overlap anywhere, so only the
     * "max 2 active reservations" rule (c = 5 is odd) can stop them - and exactly 2 may pass.
     */
    @Test
    void sameUserCannotGetMoreThanTwoActiveReservationsInParallel() throws Exception {
        String tag = getClass().getSimpleName().substring(0, 4) + System.nanoTime() % 100_000;
        AppUser user = userRepository.save(new AppUser("max2_355_" + tag, "Max two test 355/2026"));
        List<Vehicle> vehicles = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            vehicles.add(vehicleRepository.save(new Vehicle("M2-" + tag + i, "Dacia", "Sandero", 2023,
                    VehicleCategory.CAR, new BigDecimal("3000.00"), 0)));
        }
        LocalDateTime start = LocalDateTime.now().plusDays(120).truncatedTo(ChronoUnit.HOURS);

        ExecutorService pool = Executors.newFixedThreadPool(vehicles.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (Vehicle v : vehicles) {
            results.add(pool.submit(() -> {
                go.await();
                try {
                    reservationService.reserve(new ReservationRequest(v.getId(), user.getId(), start, start.plusDays(1)));
                    return true;
                } catch (ConflictException | OptimisticLockingFailureException | PessimisticLockingFailureException e) {
                    return false;
                }
            }));
        }
        go.countDown();

        int successes = 0;
        for (Future<Boolean> f : results) {
            if (f.get(60, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdown();

        assertThat(successes).isEqualTo(2);
        assertThat(reservationRepository.countByUserIdAndStatus(user.getId(), ReservationStatus.ACTIVE)).isEqualTo(2);
    }
}
