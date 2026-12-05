package rs.vozni355.b.web.dto;

import java.time.LocalDateTime;

public record ServiceRecordResponse(
        long id,
        long vehicleId,
        LocalDateTime openedAt,
        LocalDateTime closedAt,
        int mileageAtOpen,
        String reason) {
}
