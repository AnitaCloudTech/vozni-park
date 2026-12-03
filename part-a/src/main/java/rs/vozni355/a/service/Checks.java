package rs.vozni355.a.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import rs.vozni355.a.dto.UserRequest;
import rs.vozni355.a.dto.VehicleRequest;
import rs.vozni355.a.exception.BadRequestException;

/**
 * Hand written input validation - in Part B the same rules are Bean Validation
 * annotations on the DTOs. Messages use the "field: problem" form so both parts look alike.
 */
final class Checks {

    static final int MAX_PAGE_SIZE = 100;

    private Checks() {
    }

    static void paging(int page, int size) {
        List<String> errors = new ArrayList<>();
        if (page < 0) {
            errors.add("page: must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            errors.add("size: must be between 1 and " + MAX_PAGE_SIZE);
        }
        throwIfAny(errors);
    }

    static void body(Object body) {
        if (body == null) {
            throw new BadRequestException("Request body is required");
        }
    }

    static void vehicle(VehicleRequest r) {
        body(r);
        List<String> errors = new ArrayList<>();
        text(errors, "registration", r.registration(), 20);
        text(errors, "make", r.make(), 50);
        text(errors, "model", r.model(), 50);
        if (r.productionYear() == null) {
            errors.add("productionYear: must not be null");
        } else if (r.productionYear() < 1980 || r.productionYear() > 2100) {
            errors.add("productionYear: must be between 1980 and 2100");
        }
        if (r.category() == null) {
            errors.add("category: must not be null");
        }
        if (r.dailyRate() == null) {
            errors.add("dailyRate: must not be null");
        } else if (r.dailyRate().compareTo(new BigDecimal("0.01")) < 0) {
            errors.add("dailyRate: must be greater than or equal to 0.01");
        } else if (r.dailyRate().stripTrailingZeros().scale() > 2) {
            errors.add("dailyRate: at most 2 decimal places");
        }
        if (r.initialMileage() != null && r.initialMileage() < 0) {
            errors.add("initialMileage: must be greater than or equal to 0");
        }
        throwIfAny(errors);
    }

    static void user(UserRequest r) {
        body(r);
        List<String> errors = new ArrayList<>();
        text(errors, "username", r.username(), 50);
        if (r.username() != null && !r.username().isBlank() && r.username().trim().length() < 3) {
            errors.add("username: size must be between 3 and 50");
        }
        text(errors, "fullName", r.fullName(), 100);
        throwIfAny(errors);
    }

    static void require(List<String> errors, String field, Object value) {
        if (value == null) {
            errors.add(field + ": must not be null");
        }
    }

    static void throwIfAny(List<String> errors) {
        if (!errors.isEmpty()) {
            // sorted so the message is stable between runs (and close to what Spring prints)
            errors.sort(String::compareTo);
            throw new BadRequestException(String.join("; ", errors));
        }
    }

    private static void text(List<String> errors, String field, String value, int max) {
        if (value == null || value.isBlank()) {
            errors.add(field + ": must not be blank");
        } else if (value.length() > max) {
            errors.add(field + ": size must be between 0 and " + max);
        }
    }
}
