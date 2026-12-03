package rs.vozni355.a.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import rs.vozni355.a.db.Jdbc;
import rs.vozni355.a.model.AppUser;

public class UserDao {

    private static final String COLUMNS = "id, username, full_name, created_at";

    public Optional<AppUser> findById(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT " + COLUMNS + " FROM users WHERE id = ?", UserDao::map, id);
    }

    /**
     * Locks the user row until commit. Used by the protected reservation modes so that
     * two parallel reservations of the SAME user can't both pass the "max 2 active" check.
     */
    public Optional<AppUser> findByIdForUpdate(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT " + COLUMNS + " FROM users WHERE id = ? FOR UPDATE", UserDao::map, id);
    }

    public List<AppUser> findPage(Connection c, int limit, long offset) throws SQLException {
        return Jdbc.query(c, "SELECT " + COLUMNS + " FROM users ORDER BY id LIMIT ? OFFSET ?",
                UserDao::map, limit, offset);
    }

    public long count(Connection c) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM users");
    }

    public boolean usernameTaken(Connection c, String username) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM users WHERE username = ?", username) > 0;
    }

    public long insert(Connection c, String username, String fullName, LocalDateTime createdAt) throws SQLException {
        return Jdbc.insert(c, "INSERT INTO users (username, full_name, created_at) VALUES (?, ?, ?)",
                username, fullName, createdAt);
    }

    private static AppUser map(ResultSet rs) throws SQLException {
        return new AppUser(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getObject("created_at", LocalDateTime.class));
    }
}
