package rs.vozni355.a.dto;

import java.time.LocalDateTime;

public record ReservationRequest(Long vehicleId, Long userId, LocalDateTime startAt, LocalDateTime endAt) {
}
