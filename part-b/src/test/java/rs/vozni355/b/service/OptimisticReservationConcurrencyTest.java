package rs.vozni355.b.service;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"app.lock-mode=optimistic", "app.race-delay-ms=20"})
class OptimisticReservationConcurrencyTest extends AbstractReservationConcurrencyTest {
}
