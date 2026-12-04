# CLAUDE.md

A movie ticket booking app with two versions in one repo:

| Version | Folder | What it is |
|---|---|---|
| v1.0.0 | `src/`, `libs/`, `images/` | The original JavaFX desktop app (monolith, Eclipse project, JDBC straight to MySQL) |
| v2.0.0 | `backend/` | Spring Boot microservices: `api-gateway`, `user-service`, `movie-service`, `booking-service` |

A web front end for v2 is planned but doesn't exist yet.

## Rules
- **Don't change the old app in `src/`** unless asked. It's kept as v1.0.0.
- Explain things in clear, simple, everyday English. No jargon.
- Keep each service independent. A service must never read another service's database or share Java code with another service. Talk over HTTP instead (see `booking-service/.../client/MovieClient.java`). Small helpers like `error/` and `web/CurrentUser` are copied into each service on purpose.

## Commands (run from `backend/`)
```bash
mvn test                                   # all tests, uses in-memory H2, no Docker/MySQL needed
mvn -pl movie-service test                 # one service
docker compose up --build                  # full stack at http://localhost:8080
./scripts/smoke-test.sh                    # 24 end-to-end checks against the running stack (needs curl, jq)
docker compose down -v                     # stop and wipe databases and posters
```
Default manager login: `manager` / `manager123`. Settings go in `.env` (copy it from `.env.example`).

## How the backend works
- **Only the gateway (port 8080) is public.** It checks the JWT and adds `X-User-Name`, `X-User-Role` and `X-User-Full-Name` (URL-encoded) headers. Services trust these headers and check roles with `CurrentUser.requireRole(...)`. The gateway removes these headers if a caller sends them.
- Public routes (no token) are listed in `api-gateway/.../JwtAuthenticationFilter.java` (`PUBLIC_ROUTES`). Add new public endpoints there.
- Roles: `USER` (customer), `ADMIN` (movies, all bookings) and `MANAGER` (admin accounts, dashboard). Only USER can sign up. The manager account is created at startup by `ManagerSeeder`.
- **Database:** each service has its own database and login (created by `docker/mysql/01-create-databases.sh`). Tables come from Flyway (`src/main/resources/db/migration`), and Hibernate is set to `validate`. To change a table, **add a new `V2__...sql` file. Never edit an existing migration.**
- Bookings keep a copy of the movie title, customer name and prices at booking time. That's on purpose.
- Errors are always JSON `{timestamp, status, error, message}` from each service's `GlobalExceptionHandler`. Throw `ApiException(HttpStatus, message)` for expected errors.
- Startup data (manager account, sample movies) uses `SmartInitializingSingleton` so it's ready **before** the web server accepts requests. Don't switch it back to `ApplicationRunner`, which caused a login-too-early bug.
- The Docker image runs as a non-root user. Any folder a service writes to (like `/app/data/posters`) must be created and `chown`ed in the `Dockerfile`, or writes fail.

## Testing notes
- Each service has an integration test (`@SpringBootTest` + MockMvc) that fakes the gateway headers. `booking-service` mocks `MovieClient` with `@MockBean`.
- After changing an API, update the README API table (`backend/README.md`), the smoke test script and the Postman collection (`backend/postman/`).
