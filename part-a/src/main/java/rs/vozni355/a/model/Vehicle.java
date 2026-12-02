package rs.vozni355.a.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One row of the vehicles table. Immutable - updates go through the DAO. */
public record Vehicle(
        long id,
        String registration,
        String make,
        String model,
        int productionYear,
        VehicleCategory category,
        VehicleStatus status,
        int mileage,
        int lastServiceMileage,
        BigDecimal dailyRate,
        LocalDateTime lastReservedAt,
        long version) {

    public int kmSinceService() {
        return mileage - lastServiceMileage;
    }
}
