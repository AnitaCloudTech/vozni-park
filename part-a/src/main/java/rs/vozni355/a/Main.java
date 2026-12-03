package rs.vozni355.a;

import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rs.vozni355.a.config.AppConfig;
import rs.vozni355.a.dao.ReservationDao;
import rs.vozni355.a.dao.ServiceRecordDao;
import rs.vozni355.a.dao.UserDao;
import rs.vozni355.a.dao.VehicleDao;
import rs.vozni355.a.db.DataSourceFactory;
import rs.vozni355.a.db.TransactionRunner;
import rs.vozni355.a.rest.ObjectMapperProvider;
import rs.vozni355.a.rest.ReservationResource;
import rs.vozni355.a.rest.UserResource;
import rs.vozni355.a.rest.VehicleResource;
import rs.vozni355.a.rest.error.ApiExceptionMapper;
import rs.vozni355.a.rest.error.CatchAllMapper;
import rs.vozni355.a.rest.error.JsonErrorMapper;
import rs.vozni355.a.rest.error.WebApplicationExceptionMapper;
import rs.vozni355.a.service.ReservationService;
import rs.vozni355.a.service.UserService;
import rs.vozni355.a.service.VehicleService;

/**
 * Entry point for Part A. All objects are created and wired by hand right here -
 * no DI container, so it's easy to see exactly who depends on whom.
 */
public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) throws InterruptedException {
        AppConfig config = AppConfig.load();
        HikariDataSource dataSource = DataSourceFactory.create(config);
        TransactionRunner tx = new TransactionRunner(dataSource);

        VehicleDao vehicleDao = new VehicleDao();
        UserDao userDao = new UserDao();
        ReservationDao reservationDao = new ReservationDao();
        ServiceRecordDao serviceRecordDao = new ServiceRecordDao();

        VehicleService vehicleService = new VehicleService(tx, vehicleDao, reservationDao, serviceRecordDao,
                config.rules());
        UserService userService = new UserService(tx, userDao);
        ReservationService reservationService = new ReservationService(tx, vehicleDao, userDao, reservationDao,
                serviceRecordDao, config.rules(), config.lockMode(), config.raceDelayMs());

        ResourceConfig app = new ResourceConfig()
                .register(new VehicleResource(vehicleService))
                .register(new UserResource(userService))
                .register(new ReservationResource(reservationService))
                // without this Jersey registers its own Jackson exception mappers and ours never run
                .register(JacksonFeature.withoutExceptionMappers())
                .register(ObjectMapperProvider.class)
                .register(ApiExceptionMapper.class)
                .register(JsonErrorMapper.class)
                .register(WebApplicationExceptionMapper.class)
                .register(CatchAllMapper.class);

        URI baseUri = URI.create("http://0.0.0.0:" + config.port() + "/api/");
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(baseUri, app);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdownNow();
            dataSource.close();
        }));

        log.info("Part A (index 355/2026) running on http://localhost:{}/api", config.port());
        log.info("lock-mode={}, isolation={}, race-delay={}ms, rules={}",
                config.lockMode(), config.isolation(), config.raceDelayMs(), config.rules());
        Thread.currentThread().join();
    }
}
