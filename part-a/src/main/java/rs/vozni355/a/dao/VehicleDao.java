package rs.vozni355.a.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.db.Jdbc;
import rs.vozni355.a.model.Vehicle;
import rs.vozni355.a.model.VehicleCategory;
import rs.vozni355.a.model.VehicleStatus;

/**
 * Every method takes the Connection from the service. The DAO never opens,
 * commits or closes anything, otherwise one operation would be split
 * into several independent transactions.
 */
public class VehicleDao {

    private static final String COLUMNS = "id, registration, make, model, production_year, category, status, "
            + "mileage, last_service_mileage, daily_rate, last_reserved_at, version";

    public Optional<Vehicle> findById(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT " + COLUMNS + " FROM vehicles WHERE id = ?", VehicleDao::map, id);
    }

    /**
     * Pessimistic variant: locks the vehicle row until commit/rollback.
     * Any other transaction asking for the same row with FOR UPDATE waits here.
     */
    public Optional<Vehicle> findByIdForUpdate(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT " + COLUMNS + " FROM vehicles WHERE id = ? FOR UPDATE", VehicleDao::map, id);
    }

    public List<Vehicle> findPage(Connection c, VehicleStatus status, VehicleCategory category,
                                  int limit, long offset) throws SQLException {
        SqlFilter f = filter(status, category);
        String sql = "SELECT " + COLUMNS + " FROM vehicles" + f.where() + " ORDER BY id LIMIT ? OFFSET ?";
        return Jdbc.query(c, sql, VehicleDao::map, f.params(limit, offset));
    }

    public long count(Connection c, VehicleStatus status, VehicleCategory category) throws SQLException {
        SqlFilter f = filter(status, category);
        return Jdbc.count(c, "SELECT COUNT(*) FROM vehicles" + f.where(), f.params());
    }

    public boolean registrationTaken(Connection c, String registration, Long exceptId) throws SQLException {
        if (exceptId == null) {
            return Jdbc.count(c, "SELECT COUNT(*) FROM vehicles WHERE registration = ?", registration) > 0;
        }
        return Jdbc.count(c, "SELECT COUNT(*) FROM vehicles WHERE registration = ? AND id <> ?",
                registration, exceptId) > 0;
    }

    /** Retired vehicles don't count toward the fleet capacity. */
    public long countNotRetired(Connection c) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM vehicles WHERE status <> ?", VehicleStatus.RETIRED);
    }

    /**
     * Same count as countNotRetired, but with FOR UPDATE. Under REPEATABLE READ InnoDB locks
     * every scanned row and the gaps between them, so a second "add vehicle" waits here until
     * the first one commits, and then sees the new vehicle in its count.
     */
    public long lockAndCountNotRetired(Connection c) throws SQLException {
        return Jdbc.query(c, "SELECT id FROM vehicles WHERE status <> ? FOR UPDATE",
                rs -> rs.getLong(1), VehicleStatus.RETIRED).size();
    }

    public long insert(Connection c, String registration, String make, String model, int productionYear,
                       VehicleCategory category, int mileage, BigDecimal dailyRate) throws SQLException {
        // a brand new vehicle counts as freshly serviced, so last_service_mileage = mileage
        return Jdbc.insert(c, """
                INSERT INTO vehicles (registration, make, model, production_year, category, status,
                                      mileage, last_service_mileage, daily_rate, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, registration, make, model, productionYear, category, VehicleStatus.AVAILABLE,
                mileage, mileage, dailyRate);
    }

    /**
     * Every write below checks the version it read before and bumps it.
     * 0 rows updated means somebody else changed the row in the meantime.
     */
    public int update(Connection c, long id, long expectedVersion, String registration, String make, String model,
                      int productionYear, VehicleCategory category, BigDecimal dailyRate) throws SQLException {
        return Jdbc.update(c, """
                UPDATE vehicles
                   SET registration = ?, make = ?, model = ?, production_year = ?, category = ?, daily_rate = ?,
                       version = version + 1
                 WHERE id = ? AND version = ?
                """, registration, make, model, productionYear, category, dailyRate, id, expectedVersion);
    }

    /**
     * Used by the protected reservation modes. The interesting part is the WHERE:
     * if two transactions read version N, only the first one can move it to N+1,
     * the second one gets 0 rows back (InnoDB re-reads the latest committed row for UPDATE).
     */
    public int touchForReservation(Connection c, long id, long expectedVersion, LocalDateTime at) throws SQLException {
        return Jdbc.update(c,
                "UPDATE vehicles SET last_reserved_at = ?, version = version + 1 WHERE id = ? AND version = ?",
                at, id, expectedVersion);
    }

    public int updateMileageAndStatus(Connection c, long id, long expectedVersion, int mileage, VehicleStatus status)
            throws SQLException {
        return Jdbc.update(c,
                "UPDATE vehicles SET mileage = ?, status = ?, version = version + 1 WHERE id = ? AND version = ?",
                mileage, status, id, expectedVersion);
    }

    public int markServiced(Connection c, long id, long expectedVersion) throws SQLException {
        return Jdbc.update(c, """
                UPDATE vehicles
                   SET status = ?, last_service_mileage = mileage, version = version + 1
                 WHERE id = ? AND version = ?
                """, VehicleStatus.AVAILABLE, id, expectedVersion);
    }

    public int updateStatus(Connection c, long id, long expectedVersion, VehicleStatus status) throws SQLException {
        return Jdbc.update(c, "UPDATE vehicles SET status = ?, version = version + 1 WHERE id = ? AND version = ?",
                status, id, expectedVersion);
    }

    public int delete(Connection c, long id) throws SQLException {
        return Jdbc.update(c, "DELETE FROM vehicles WHERE id = ?", id);
    }

    private static SqlFilter filter(VehicleStatus status, VehicleCategory category) {
        return new SqlFilter().eq("status", status).eq("category", category);
    }

    private static Vehicle map(ResultSet rs) throws SQLException {
        return new Vehicle(
                rs.getLong("id"),
                rs.getString("registration"),
                rs.getString("make"),
                rs.getString("model"),
                rs.getInt("production_year"),
                VehicleCategory.valueOf(rs.getString("category")),
                VehicleStatus.valueOf(rs.getString("status")),
                rs.getInt("mileage"),
                rs.getInt("last_service_mileage"),
                rs.getBigDecimal("daily_rate"),
                rs.getObject("last_reserved_at", LocalDateTime.class),
                rs.getLong("version"));
    }
}
