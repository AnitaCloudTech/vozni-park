package rs.vozni355.a.model;

import java.time.LocalDateTime;

public record ServiceRecord(
        long id,
        long vehicleId,
        LocalDateTime openedAt,
        LocalDateTime closedAt,
        int mileageAtOpen,
        String reason) {
}
