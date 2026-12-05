package rs.vozni355.b.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import rs.vozni355.b.domain.VehicleCategory;

/** initialMileage is used on create only, later the odometer changes through returns. */
public record VehicleRequest(
        @NotBlank @Size(max = 20) String registration,
        @NotBlank @Size(max = 50) String make,
        @NotBlank @Size(max = 50) String model,
        @NotNull @Min(1980) @Max(2100) Integer productionYear,
        @NotNull VehicleCategory category,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal dailyRate,
        @PositiveOrZero Integer initialMileage) {
}
