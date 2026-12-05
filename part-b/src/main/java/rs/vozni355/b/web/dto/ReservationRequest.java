package rs.vozni355.b.web.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Period rules (end after start, max length, future) are checked in the service. */
public record ReservationRequest(
        @NotNull Long vehicleId,
        @NotNull Long userId,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt) {
}
