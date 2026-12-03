package rs.vozni355.a.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.db.Jdbc;
import rs.vozni355.a.model.ServiceRecord;

public class ServiceRecordDao {

    private static final String COLUMNS = "id, vehicle_id, opened_at, closed_at, mileage_at_open, reason";

    public long insert(Connection c, long vehicleId, LocalDateTime openedAt, int mileageAtOpen, String reason)
            throws SQLException {
        return Jdbc.insert(c,
                "INSERT INTO service_records (vehicle_id, opened_at, mileage_at_open, reason) VALUES (?, ?, ?, ?)",
                vehicleId, openedAt, mileageAtOpen, reason);
    }

    public Optional<ServiceRecord> findOpen(Connection c, long vehicleId) throws SQLException {
        return Jdbc.queryOne(c, "SELECT " + COLUMNS + " FROM service_records "
                + "WHERE vehicle_id = ? AND closed_at IS NULL ORDER BY opened_at DESC LIMIT 1",
                ServiceRecordDao::map, vehicleId);
    }

    public int close(Connection c, long id, LocalDateTime closedAt) throws SQLException {
        return Jdbc.update(c, "UPDATE service_records SET closed_at = ? WHERE id = ?", closedAt, id);
    }

    public List<ServiceRecord> findPageByVehicle(Connection c, long vehicleId, int limit, long offset)
            throws SQLException {
        return Jdbc.query(c, "SELECT " + COLUMNS + " FROM service_records WHERE vehicle_id = ? "
                + "ORDER BY id LIMIT ? OFFSET ?", ServiceRecordDao::map, vehicleId, limit, offset);
    }

    public long countByVehicle(Connection c, long vehicleId) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM service_records WHERE vehicle_id = ?", vehicleId);
    }

    private static ServiceRecord map(ResultSet rs) throws SQLException {
        return new ServiceRecord(
                rs.getLong("id"),
                rs.getLong("vehicle_id"),
                rs.getObject("opened_at", LocalDateTime.class),
                rs.getObject("closed_at", LocalDateTime.class),
                rs.getInt("mileage_at_open"),
                rs.getString("reason"));
    }
}
