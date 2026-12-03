package rs.vozni355.a.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/** Every started 24h block is charged as a full day. Same formula in Part B. */
final class Pricing {

    private static final long MINUTES_PER_DAY = 24 * 60;

    private Pricing() {
    }

    static BigDecimal totalPrice(BigDecimal dailyRate, LocalDateTime startAt, LocalDateTime endAt) {
        long minutes = Duration.between(startAt, endAt).toMinutes();
        long days = Math.max(1, (minutes + MINUTES_PER_DAY - 1) / MINUTES_PER_DAY);
        return dailyRate.multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
    }
}
