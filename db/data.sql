-- Test data for index 355/2026.
-- Every username / registration carries 355 so the data cannot be mixed up with another student.
-- Ids are fixed on purpose: the load test uses vehicle 10 and users 101..150.

INSERT INTO users (id, username, full_name) VALUES
    (1, 'marko.355', 'Marko Petrovic (355/2026)'),
    (2, 'ana.355',   'Ana Jovanovic (355/2026)'),
    (3, 'jovan.355', 'Jovan Nikolic (355/2026)');

-- 50 users for the load test: load355_01 .. load355_50 (ids 101..150)
INSERT INTO users (id, username, full_name)
WITH RECURSIVE seq (n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 50
)
SELECT 100 + n, CONCAT('load355_', LPAD(n, 2, '0')), CONCAT('Load Test User ', n, ' (355/2026)')
FROM seq;

INSERT INTO vehicles (id, registration, make, model, production_year, category, status, mileage, last_service_mileage, daily_rate) VALUES
    (1,  'BG-355-AA', 'Skoda',      'Octavia',  2021, 'CAR',   'AVAILABLE',   42150,  40000,  4500.00),
    (2,  'BG-355-AB', 'Volkswagen', 'Golf',     2020, 'CAR',   'AVAILABLE',   61800,  60000,  4200.00),
    (3,  'BG-355-AC', 'Toyota',     'Corolla',  2022, 'CAR',   'AVAILABLE',   18900,   9500,  4800.00),
    (4,  'BG-355-AD', 'Renault',    'Clio',     2019, 'CAR',   'IN_SERVICE',  85300,  75000,  3500.00),
    (5,  'NS-355-VA', 'Ford',       'Transit',  2021, 'VAN',   'AVAILABLE',   97200,  90000,  7900.00),
    (6,  'NS-355-VB', 'Mercedes',   'Sprinter', 2023, 'VAN',   'AVAILABLE',   12400,  10000,  9500.00),
    (7,  'NI-355-TA', 'Iveco',      'Daily',    2018, 'TRUCK', 'AVAILABLE',  143000, 140000, 12000.00),
    (8,  'NI-355-TB', 'MAN',        'TGL',      2017, 'TRUCK', 'RETIRED',    310500, 300000, 15000.00),
    (9,  'KG-355-AE', 'Dacia',      'Logan',    2022, 'CAR',   'AVAILABLE',   30100,  25000,  3200.00),
    -- dedicated vehicle for the concurrency test, nothing else touches it
    (10, 'LT-355-01', 'Fiat',       'Tipo',     2024, 'CAR',   'AVAILABLE',    5000,   5000,  4000.00);

INSERT INTO reservations (vehicle_id, user_id, start_at, end_at, status, total_price, created_at, returned_at, return_mileage) VALUES
    (1, 1, '2026-09-01 08:00:00', '2026-09-03 08:00:00', 'COMPLETED',  9000.00, '2026-08-20 10:15:00', '2026-09-03 07:40:00', 42150),
    (2, 2, '2026-10-10 09:00:00', '2026-10-11 09:00:00', 'CANCELLED',  4200.00, '2026-10-01 12:00:00', NULL, NULL),
    (1, 2, '2027-01-15 09:00:00', '2027-01-17 09:00:00', 'ACTIVE',     9000.00, '2026-11-20 14:30:00', NULL, NULL),
    (5, 3, '2027-02-01 07:00:00', '2027-02-04 07:00:00', 'ACTIVE',    23700.00, '2026-11-25 09:05:00', NULL, NULL);

INSERT INTO service_records (vehicle_id, opened_at, closed_at, mileage_at_open, reason) VALUES
    (4, '2026-11-28 16:00:00', NULL, 85300, 'Automatic: 10300 km since last service (threshold 10000 km)'),
    (6, '2026-06-10 08:00:00', '2026-06-11 15:00:00', 10000, 'Automatic: 10000 km since last service (threshold 10000 km)');
