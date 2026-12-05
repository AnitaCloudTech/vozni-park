package rs.vozni355.b.web.dto;

import java.math.BigDecimal;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;

public record VehicleResponse(
        long id,
        String registration,
        String make,
        String model,
        int productionYear,
        VehicleCategory category,
        VehicleStatus status,
        int mileage,
        int lastServiceMileage,
        int kmUntilService,
        BigDecimal dailyRate,
        long version) {
}
