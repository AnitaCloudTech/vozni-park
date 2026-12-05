package rs.vozni355.b.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import rs.vozni355.b.domain.ReservationStatus;

public record ReservationResponse(
        long id,
        long vehicleId,
        String vehicleRegistration,
        long userId,
        String username,
        LocalDateTime startAt,
        LocalDateTime endAt,
        ReservationStatus status,
        BigDecimal totalPrice,
        LocalDateTime createdAt,
        LocalDateTime returnedAt,
        Integer returnMileage) {
}
