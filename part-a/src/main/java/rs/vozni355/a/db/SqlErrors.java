package rs.vozni355.a.db;

import java.sql.SQLException;
import rs.vozni355.a.exception.ConflictException;

/** Turns the few SQL errors we expect into API errors, everything else becomes a 500. */
public final class SqlErrors {

    private static final int MYSQL_DEADLOCK = 1213;
    private static final int MYSQL_LOCK_WAIT_TIMEOUT = 1205;
    private static final int MYSQL_DUPLICATE_KEY = 1062;

    private SqlErrors() {
    }

    public static RuntimeException translate(SQLException e) {
        int code = e.getErrorCode();
        String state = e.getSQLState() == null ? "" : e.getSQLState();

        if (code == MYSQL_DEADLOCK || code == MYSQL_LOCK_WAIT_TIMEOUT || state.equals("40001")) {
            // happens e.g. with SERIALIZABLE and no explicit locking - the DB picked a victim
            return new ConflictException("Concurrent update detected, the transaction was rolled back. Please retry.");
        }
        if (code == MYSQL_DUPLICATE_KEY || state.startsWith("23")) {
            return new ConflictException("Data integrity violation: " + e.getMessage());
        }
        return new DataAccessException(e);
    }

    public static class DataAccessException extends RuntimeException {
        public DataAccessException(SQLException cause) {
            super("Database error: " + cause.getMessage(), cause);
        }
    }
}
