package rs.vozni355.a.db;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * One business operation = one connection = one transaction.
 *
 * This is basically the hand written version of what @Transactional does in Part B:
 * borrow a connection, turn autocommit off, run the work, commit, and roll back
 * if anything blows up. The connection is then handed to every DAO call, so all
 * statements of one operation end up in the same transaction.
 */
public class TransactionRunner {

    @FunctionalInterface
    public interface TxWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final DataSource dataSource;

    public TransactionRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> T inTransaction(TxWork<T> work) {
        return execute(work, false);
    }

    /** Same as inTransaction, but tells the driver we won't write (like readOnly = true). */
    public <T> T readOnly(TxWork<T> work) {
        return execute(work, true);
    }

    private <T> T execute(TxWork<T> work, boolean readOnly) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            connection.setReadOnly(readOnly);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (Throwable e) {
                rollbackQuietly(connection, e);
                throw e;
            }
            // Hikari resets readOnly/autocommit when the connection goes back to the pool
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        }
    }

    private static void rollbackQuietly(Connection connection, Throwable original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            // keep the original problem, the rollback failure is secondary
            original.addSuppressed(rollbackError);
        }
    }
}
