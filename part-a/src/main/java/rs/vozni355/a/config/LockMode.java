package rs.vozni355.a.config;

import java.util.Locale;

/** Which protection the reservation flow uses. Picked at startup, see config.properties. */
public enum LockMode {
    NONE,
    PESSIMISTIC,
    OPTIMISTIC;

    public static LockMode parse(String value) {
        return LockMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
