# SheRoute Desktop (Java Swing + Core Java + JDBC + MySQL)

A desktop rebuild of **SheRoute** using the 4-layer Java stack:

1. **Java Swing (`com.sheroute.ui`)**: Login/Register, Dashboard, Route Search & Comparison, and Trusted Contacts screens.
2. **Core Java (`com.sheroute.service`, `com.sheroute.model`)**: Input validation (`ValidationService`), salted PBKDF2 password hashing (`PasswordUtils`, `AuthService`), and weighted route safety scoring & comparison (`SafetyComparisonService`).
3. **JDBC (`com.sheroute.db`, `com.sheroute.dao`)**: Parameterized SQL queries via `DatabaseConfig`, `UserDao`, `ContactDao`, and `RouteDao`.
4. **MySQL (`database/schema.sql`)**: `sheroute_db` tables (`users`, `emergency_contacts`, `route_safety_data`, `journeys`, `sos_logs`).

## Prerequisites

- **Java JDK 17+** (verified with JDK 24)
- **MySQL Server 8.0+**

## Setup & Run

1. Initialize the MySQL database if not already created:
   ```cmd
   mysql -u root -p < database\schema.sql
   ```
2. Update `db.properties` with your MySQL credentials (`db.host`, `db.port`, `db.name`, `db.user`, `db.password`).
3. Build and launch:
   ```cmd
   cd SheRouteJava
   build.bat
   run.bat
   ```
