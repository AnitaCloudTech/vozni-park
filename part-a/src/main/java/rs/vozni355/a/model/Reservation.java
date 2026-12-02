package rs.vozni355.a.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Reservation row plus the vehicle registration and username. The DAO reads all of it
 * in one JOIN, which is the manual counterpart of JOIN FETCH in Part B.
 */
public record Reservation(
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
