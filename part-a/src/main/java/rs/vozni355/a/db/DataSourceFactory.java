package rs.vozni355.a.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import rs.vozni355.a.config.AppConfig;

public final class DataSourceFactory {

    private DataSourceFactory() {
    }

    public static HikariDataSource create(AppConfig config) {
        HikariConfig hc = new HikariConfig();
        hc.setPoolName("vozni-park-a");
        hc.setJdbcUrl(config.dbUrl());
        hc.setUsername(config.dbUser());
        hc.setPassword(config.dbPassword());
        hc.setMaximumPoolSize(config.poolSize());
        // we always work inside explicit transactions, so autocommit is off from the start
        hc.setAutoCommit(false);
        hc.setTransactionIsolation("TRANSACTION_" + config.isolation());
        return new HikariDataSource(hc);
    }
}
