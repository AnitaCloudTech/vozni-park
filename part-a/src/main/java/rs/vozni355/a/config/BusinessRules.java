package rs.vozni355.a.config;

/**
 * Rule parameters for index 355/2026 (c = 5). Defaults live in config.properties,
 * they are not hardcoded here so they can be changed live during the defense.
 */
public record BusinessRules(
        int serviceThresholdKm,
        int maxReservationDays,
        int fleetCapacity,
        int maxActiveReservationsPerUser) {
}
