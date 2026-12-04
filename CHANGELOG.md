# Changelog

## v2.0.0 – Microservices backend

The app's logic now runs as a set of small REST services instead of one desktop program. The original JavaFX app is still in `src/` and hasn't changed. A new front end will come later.

### Added
- `backend/` folder with four Spring Boot services (Java 21):
  - **api-gateway**: the single entry point. It checks JWT login tokens and routes each request.
  - **user-service**: sign up, login, password change and reset, and the manager managing admins.
  - **movie-service**: movie list, add/edit/delete movies, and poster upload and download.
  - **booking-service**: ticket booking, receipts, the all-bookings list and the dashboard summary.
- A separate MySQL database for each service. Flyway creates the tables automatically.
- Docker Compose setup: `cd backend && docker compose up --build`.
- Automated tests (32), an end-to-end smoke test script (24 checks) and a Postman collection.

### Changed and fixed compared with v1
- Database settings come from environment variables instead of being written in the code.
- Passwords are hashed with BCrypt instead of unsalted SHA-256.
- Forgot password needs the matching email, not just a username.
- The server checks every booking: the movie must exist, with at least 1 ticket and at most 10 per type.
- Ticket prices are set in config, and the total is worked out on the server.
- Posters are uploaded to the server instead of saved as local file paths.
- Roles are checked on every request, not just by which screen opened.

See [`backend/README.md`](backend/README.md) for details.

## v1.0.0 – Original desktop app (monolith)

The first version: a single JavaFX desktop program that talks straight to one MySQL database. Built as the ITMD 510 final project (Fall 2023).

- **User:** browse movies, buy Premium ($25) and Normal ($15) tickets, see the latest receipt.
- **Admin:** add, update and delete movies with posters, and see all bookings.
- **Manager:** manage admin accounts, plus a sales dashboard.
- Tech: Java, JavaFX (FXML + CSS), JDBC, MySQL Connector/J, FontAwesomeFX. Eclipse project.
