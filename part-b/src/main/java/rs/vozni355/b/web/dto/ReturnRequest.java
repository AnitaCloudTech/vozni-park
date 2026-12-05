package rs.vozni355.b.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ReturnRequest(@NotNull @PositiveOrZero Integer mileage) {
}
