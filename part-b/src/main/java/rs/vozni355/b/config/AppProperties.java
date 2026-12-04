package rs.vozni355.b.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Everything under "app." in application.yml. Can be overridden with --app.lock-mode=... */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("pessimistic") LockMode lockMode,
        @DefaultValue("0") long raceDelayMs,
        @DefaultValue Rules rules) {

    public record Rules(
            @DefaultValue("10000") int serviceThresholdKm,
            @DefaultValue("4") int maxReservationDays,
            @DefaultValue("15") int fleetCapacity,
            @DefaultValue("2") int maxActiveReservationsPerUser) {
    }
}
