package rs.vozni355.a.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Plain config loading - no framework. config.properties from the classpath first,
 * then whatever was passed with -D on the command line overrides it.
 */
public record AppConfig(
        int port,
        String dbUrl,
        String dbUser,
        String dbPassword,
        int poolSize,
        String isolation,
        LockMode lockMode,
        long raceDelayMs,
        BusinessRules rules) {

    public static AppConfig load() {
        Properties p = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/config.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read config.properties", e);
        }
        for (String key : System.getProperties().stringPropertyNames()) {
            if (key.startsWith("app.") || key.startsWith("db.") || key.startsWith("server.")) {
                p.setProperty(key, System.getProperty(key));
            }
        }

        BusinessRules rules = new BusinessRules(
                intValue(p, "app.rules.service-threshold-km"),
                intValue(p, "app.rules.max-reservation-days"),
                intValue(p, "app.rules.fleet-capacity"),
                intValue(p, "app.rules.max-active-reservations-per-user"));

        return new AppConfig(
                intValue(p, "server.port"),
                required(p, "db.url"),
                required(p, "db.user"),
                p.getProperty("db.password", ""),
                intValue(p, "db.pool-size"),
                required(p, "db.isolation"),
                LockMode.parse(required(p, "app.lock-mode")),
                Long.parseLong(p.getProperty("app.race-delay-ms", "0").trim()),
                rules);
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing config key: " + key);
        }
        return value.trim();
    }

    private static int intValue(Properties p, String key) {
        return Integer.parseInt(required(p, key));
    }
}
