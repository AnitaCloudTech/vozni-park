-- Run once as MySQL root:  sudo mysql < db/create-database.sql
-- Creates the main database, a separate one for Part B tests, and the app user.
CREATE DATABASE IF NOT EXISTS vozni_park_355 CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS vozni_park_355_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'vp355'@'localhost' IDENTIFIED BY 'vp355pass';
GRANT ALL PRIVILEGES ON vozni_park_355.* TO 'vp355'@'localhost';
GRANT ALL PRIVILEGES ON vozni_park_355_test.* TO 'vp355'@'localhost';
FLUSH PRIVILEGES;
