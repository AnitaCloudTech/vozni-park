package rs.vozni355.b.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.domain.Reservation;
import rs.vozni355.b.domain.ReservationStatus;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class ReservationRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 5, 6, 9, 0);
    private static final LocalDateTime END = START.plusDays(2);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReservationRepository reservationRepository;

    private Vehicle vehicle;
    private AppUser user;

    @BeforeEach
    void setUp() {
        vehicle = em.persist(new Vehicle("RT-355-01", "Fiat", "Panda", 2023, VehicleCategory.CAR,
                new BigDecimal("3000.00"), 1000));
        user = em.persist(new AppUser("repo355_user", "Repository Test 355"));
        em.persist(new Reservation(vehicle, user, START, END, new BigDecimal("6000.00")));
        em.flush();
        em.clear();
    }

    @Test
    void overlappingPeriodIsCounted() {
        long overlapping = reservationRepository.countOverlapping(vehicle.getId(),
                START.plusDays(1), END.plusDays(1), ReservationStatus.ACTIVE);
        assertThat(overlapping).isEqualTo(1);
    }

    @Test
    void periodThatStartsExactlyAtTheEndDoesNotOverlap() {
        long overlapping = reservationRepository.countOverlapping(vehicle.getId(),
                END, END.plusDays(1), ReservationStatus.ACTIVE);
        assertThat(overlapping).isZero();
    }

    @Test
    void countsActiveReservationsOfUser() {
        assertThat(reservationRepository.countByUserIdAndStatus(user.getId(), ReservationStatus.ACTIVE)).isEqualTo(1);
    }

    @Test
    void listLoadsVehicleAndUserInTheSameQuery() {
        Page<Reservation> page = reservationRepository.findAll(
                ReservationSpecs.filter(ReservationStatus.ACTIVE, vehicle.getId(), null), PageRequest.of(0, 10));

        assertThat(page.getContent()).hasSize(1);
        Reservation r = page.getContent().get(0);
        // thanks to @EntityGraph these are real objects, not lazy proxies -> no extra SELECT per row
        assertThat(Hibernate.isInitialized(r.getVehicle())).isTrue();
        assertThat(Hibernate.isInitialized(r.getUser())).isTrue();
        assertThat(r.getUser().getUsername()).isEqualTo("repo355_user");
    }
}
