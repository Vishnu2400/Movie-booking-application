#!/bin/bash
# Runs once, the first time the MySQL container starts with an empty data volume.
# Each service gets its own database and its own login, and can only touch its own database.
set -euo pipefail

mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS users_db;
CREATE DATABASE IF NOT EXISTS movies_db;
CREATE DATABASE IF NOT EXISTS bookings_db;

CREATE USER IF NOT EXISTS 'users_svc'@'%'    IDENTIFIED BY '${USERS_DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'movies_svc'@'%'   IDENTIFIED BY '${MOVIES_DB_PASSWORD}';
CREATE USER IF NOT EXISTS 'bookings_svc'@'%' IDENTIFIED BY '${BOOKINGS_DB_PASSWORD}';

GRANT ALL PRIVILEGES ON users_db.*    TO 'users_svc'@'%';
GRANT ALL PRIVILEGES ON movies_db.*   TO 'movies_svc'@'%';
GRANT ALL PRIVILEGES ON bookings_db.* TO 'bookings_svc'@'%';
FLUSH PRIVILEGES;
SQL
