package rs.vozni355.b.repository;

import org.springframework.data.jpa.domain.Specification;
import rs.vozni355.b.domain.Reservation;
import rs.vozni355.b.domain.ReservationStatus;

public final class ReservationSpecs {

    private ReservationSpecs() {
    }

    public static Specification<Reservation> filter(ReservationStatus status, Long vehicleId, Long userId) {
        return Specification.where(hasStatus(status)).and(forVehicle(vehicleId)).and(forUser(userId));
    }

    public static Specification<Reservation> hasStatus(ReservationStatus status) {
        return status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Reservation> forVehicle(Long vehicleId) {
        return vehicleId == null ? null : (root, query, cb) -> cb.equal(root.get("vehicle").get("id"), vehicleId);
    }

    public static Specification<Reservation> forUser(Long userId) {
        return userId == null ? null : (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
    }
}
