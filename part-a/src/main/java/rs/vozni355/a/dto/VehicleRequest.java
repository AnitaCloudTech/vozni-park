package rs.vozni355.a.dto;

import java.math.BigDecimal;
import rs.vozni355.a.model.VehicleCategory;

/**
 * Body for POST and PUT /vehicles. initialMileage is only used on create,
 * mileage changes afterwards only through vehicle returns.
 */
public record VehicleRequest(
        String registration,
        String make,
        String model,
        Integer productionYear,
        VehicleCategory category,
        BigDecimal dailyRate,
        Integer initialMileage) {
}
