-- Vozni park - schema shared by Part A (JDBC) and Part B (JPA, ddl-auto=validate).
-- Index 355/2026. The script is re-runnable: it drops everything first.
-- Note: no DELIMITER tricks or procedures here, the Spring script runner splits statements on semicolons.

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS service_records;
DROP TABLE IF EXISTS reservations;
DROP TABLE IF EXISTS vehicles;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    full_name   VARCHAR(100) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_users_username UNIQUE (username)
) ENGINE = InnoDB;

CREATE TABLE vehicles (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    registration          VARCHAR(20)   NOT NULL,
    make                  VARCHAR(50)   NOT NULL,
    model                 VARCHAR(50)   NOT NULL,
    production_year       INT           NOT NULL,
    category              VARCHAR(20)   NOT NULL,
    status                VARCHAR(20)   NOT NULL DEFAULT 'AVAILABLE',
    mileage               INT           NOT NULL DEFAULT 0,
    -- odometer value when the vehicle was last serviced (or registered)
    last_service_mileage  INT           NOT NULL DEFAULT 0,
    daily_rate            DECIMAL(10,2) NOT NULL,
    -- touched by the protected reservation flows, see docs (optimistic locking)
    last_reserved_at      DATETIME(6)   NULL,
    -- optimistic locking column, @Version in Part B
    version               BIGINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_vehicles_registration UNIQUE (registration),
    CONSTRAINT ck_vehicles_category CHECK (category IN ('CAR', 'VAN', 'TRUCK')),
    CONSTRAINT ck_vehicles_status CHECK (status IN ('AVAILABLE', 'IN_SERVICE', 'RETIRED')),
    CONSTRAINT ck_vehicles_mileage CHECK (mileage >= 0 AND last_service_mileage <= mileage),
    INDEX idx_vehicles_status_category (status, category)
) ENGINE = InnoDB;

CREATE TABLE reservations (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    vehicle_id      BIGINT        NOT NULL,
    user_id         BIGINT        NOT NULL,
    start_at        DATETIME(6)   NOT NULL,
    end_at          DATETIME(6)   NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    total_price     DECIMAL(10,2) NOT NULL,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    returned_at     DATETIME(6)   NULL,
    return_mileage  INT           NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reservations_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_reservations_period CHECK (end_at > start_at),
    CONSTRAINT ck_reservations_status CHECK (status IN ('ACTIVE', 'CANCELLED', 'COMPLETED')),
    -- MySQL cannot express "no overlapping intervals" as a constraint,
    -- so this index only makes the overlap check fast. Correctness is up to the app.
    INDEX idx_reservations_vehicle_period (vehicle_id, status, start_at, end_at),
    INDEX idx_reservations_user_status (user_id, status)
) ENGINE = InnoDB;

CREATE TABLE service_records (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    vehicle_id       BIGINT       NOT NULL,
    opened_at        DATETIME(6)  NOT NULL,
    closed_at        DATETIME(6)  NULL,
    mileage_at_open  INT          NOT NULL,
    reason           VARCHAR(200) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_service_records_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    INDEX idx_service_records_vehicle (vehicle_id, closed_at)
) ENGINE = InnoDB;
