package rs.vozni355.a.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.db.Jdbc;
import rs.vozni355.a.model.Reservation;
import rs.vozni355.a.model.ReservationStatus;

public class ReservationDao {

    // one query for the list, vehicle and user data come along in the JOIN (no N+1 here by design)
    private static final String SELECT_WITH_DETAILS = """
            SELECT r.id, r.vehicle_id, v.registration, r.user_id, u.username,
                   r.start_at, r.end_at, r.status, r.total_price, r.created_at, r.returned_at, r.return_mileage
              FROM reservations r
              JOIN vehicles v ON v.id = r.vehicle_id
              JOIN users u ON u.id = r.user_id
            """;

    public Optional<Reservation> findById(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, SELECT_WITH_DETAILS + " WHERE r.id = ?", ReservationDao::map, id);
    }

    public List<Reservation> findPage(Connection c, ReservationStatus status, Long vehicleId, Long userId,
                                      int limit, long offset) throws SQLException {
        SqlFilter f = filter(status, vehicleId, userId);
        return Jdbc.query(c, SELECT_WITH_DETAILS + f.where() + " ORDER BY r.id LIMIT ? OFFSET ?",
                ReservationDao::map, f.params(limit, offset));
    }

    public long count(Connection c, ReservationStatus status, Long vehicleId, Long userId) throws SQLException {
        SqlFilter f = filter(status, vehicleId, userId);
        return Jdbc.count(c, "SELECT COUNT(*) FROM reservations r" + f.where(), f.params());
    }

    /**
     * Two periods overlap when each one starts before the other one ends.
     * Touching periods (one ends exactly when the next starts) are allowed.
     *
     * This is a plain, non-locking read. Under REPEATABLE READ it reads the snapshot,
     * so on its own it can NOT see a reservation that a parallel transaction is about to insert.
     */
    public long countOverlapping(Connection c, long vehicleId, LocalDateTime startAt, LocalDateTime endAt)
            throws SQLException {
        return Jdbc.count(c, """
                SELECT COUNT(*) FROM reservations
                 WHERE vehicle_id = ? AND status = ? AND start_at < ? AND end_at > ?
                """, vehicleId, ReservationStatus.ACTIVE, endAt, startAt);
    }

    public long countActiveByUser(Connection c, long userId) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM reservations WHERE user_id = ? AND status = ?",
                userId, ReservationStatus.ACTIVE);
    }

    public boolean existsByVehicle(Connection c, long vehicleId) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM reservations WHERE vehicle_id = ?", vehicleId) > 0;
    }

    public boolean existsActiveByVehicle(Connection c, long vehicleId) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM reservations WHERE vehicle_id = ? AND status = ?",
                vehicleId, ReservationStatus.ACTIVE) > 0;
    }

    public long insert(Connection c, long vehicleId, long userId, LocalDateTime startAt, LocalDateTime endAt,
                       BigDecimal totalPrice, LocalDateTime createdAt) throws SQLException {
        return Jdbc.insert(c, """
                INSERT INTO reservations (vehicle_id, user_id, start_at, end_at, status, total_price, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, vehicleId, userId, startAt, endAt, ReservationStatus.ACTIVE, totalPrice, createdAt);
    }

    /** Only an ACTIVE reservation can change state, the WHERE makes that atomic. */
    public int cancel(Connection c, long id) throws SQLException {
        return Jdbc.update(c, "UPDATE reservations SET status = ? WHERE id = ? AND status = ?",
                ReservationStatus.CANCELLED, id, ReservationStatus.ACTIVE);
    }

    public int complete(Connection c, long id, LocalDateTime returnedAt, int mileage) throws SQLException {
        return Jdbc.update(c, """
                UPDATE reservations SET status = ?, returned_at = ?, return_mileage = ?
                 WHERE id = ? AND status = ?
                """, ReservationStatus.COMPLETED, returnedAt, mileage, id, ReservationStatus.ACTIVE);
    }

    private static SqlFilter filter(ReservationStatus status, Long vehicleId, Long userId) {
        return new SqlFilter().eq("r.status", status).eq("r.vehicle_id", vehicleId).eq("r.user_id", userId);
    }

    private static Reservation map(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getLong("id"),
                rs.getLong("vehicle_id"),
                rs.getString("registration"),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getObject("start_at", LocalDateTime.class),
                rs.getObject("end_at", LocalDateTime.class),
                ReservationStatus.valueOf(rs.getString("status")),
                rs.getBigDecimal("total_price"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("returned_at", LocalDateTime.class),
                rs.getObject("return_mileage", Integer.class));
    }
}
