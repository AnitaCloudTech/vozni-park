package rs.vozni355.b.service;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"app.lock-mode=pessimistic", "app.race-delay-ms=20"})
class PessimisticReservationConcurrencyTest extends AbstractReservationConcurrencyTest {
}
