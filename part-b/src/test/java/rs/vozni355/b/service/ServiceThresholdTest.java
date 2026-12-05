package rs.vozni355.b.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import rs.vozni355.b.config.AppProperties;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;
import rs.vozni355.b.repository.ServiceRecordRepository;
import rs.vozni355.b.repository.UserRepository;
import rs.vozni355.b.repository.VehicleRepository;
import rs.vozni355.b.web.dto.ReservationRequest;
import rs.vozni355.b.web.dto.ReturnRequest;

/**
 * The numbers here are written out on purpose (index 355 -> c = 5 -> 5000 + 5 * 1000 = 10000 km).
 * If someone changes app.rules.service-threshold-km in application.yml, this test fails -
 * that's the "test recognizes the changed parameter" part of the defense.
 */
@SpringBootTest
@ActiveProfiles("test")
// same properties as PessimisticReservationConcurrencyTest so Spring reuses the context
@TestPropertySource(properties = {"app.lock-mode=pessimistic", "app.race-delay-ms=20"})
class ServiceThresholdTest {

    private static final int THRESHOLD_FOR_355 = 10_000;

    @Autowired
    private AppProperties properties;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ServiceRecordRepository serviceRecordRepository;

    @Test
    void thresholdMatchesIndex355() {
        assertThat(properties.rules().serviceThresholdKm()).isEqualTo(THRESHOLD_FOR_355);
        assertThat(properties.rules().maxReservationDays()).isEqualTo(4);
        assertThat(properties.rules().fleetCapacity()).isEqualTo(15);
        assertThat(properties.rules().maxActiveReservationsPerUser()).isEqualTo(2);
    }

    @Test
    void vehicleGoesToServiceExactlyAtTheThreshold() {
        long tag = System.nanoTime() % 100_000;
        Vehicle v = vehicleRepository.save(new Vehicle("ST-355-" + tag, "Skoda", "Fabia", 2022,
                VehicleCategory.CAR, new BigDecimal("3500.00"), 0));
        AppUser u = userRepository.save(new AppUser("threshold355_" + tag, "Threshold test 355/2026"));
        LocalDateTime start = LocalDateTime.now().plusDays(30).truncatedTo(ChronoUnit.HOURS);

        // one km short -> still available
        var first = reservationService.reserve(new ReservationRequest(v.getId(), u.getId(), start, start.plusDays(1)));
        reservationService.returnVehicle(first.id(), new ReturnRequest(THRESHOLD_FOR_355 - 1));
        assertThat(vehicleRepository.findById(v.getId()).orElseThrow().getStatus()).isEqualTo(VehicleStatus.AVAILABLE);

        // reaching the threshold -> service
        var second = reservationService.reserve(new ReservationRequest(v.getId(), u.getId(),
                start.plusDays(2), start.plusDays(3)));
        reservationService.returnVehicle(second.id(), new ReturnRequest(THRESHOLD_FOR_355));
        assertThat(vehicleRepository.findById(v.getId()).orElseThrow().getStatus()).isEqualTo(VehicleStatus.IN_SERVICE);
        assertThat(serviceRecordRepository.existsByVehicleId(v.getId())).isTrue();
    }
}
