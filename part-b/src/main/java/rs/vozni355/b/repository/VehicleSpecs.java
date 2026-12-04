package rs.vozni355.b.repository;

import org.springframework.data.jpa.domain.Specification;
import rs.vozni355.b.domain.Vehicle;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;

/**
 * One small Specification per filter. A null value returns null, and
 * Specification.where/and simply skip nulls, so missing query params mean "no filter".
 * Adding a new filter = one new method here + one line in filter().
 */
public final class VehicleSpecs {

    private VehicleSpecs() {
    }

    public static Specification<Vehicle> filter(VehicleStatus status, VehicleCategory category) {
        return Specification.where(hasStatus(status)).and(hasCategory(category));
    }

    public static Specification<Vehicle> hasStatus(VehicleStatus status) {
        return status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Vehicle> hasCategory(VehicleCategory category) {
        return category == null ? null : (root, query, cb) -> cb.equal(root.get("category"), category);
    }
}
