# Movie Booking – Microservices Backend

This folder is the new backend for the movie booking app. The old desktop app (in `../src`) did everything in one program and talked straight to one shared database. Here the same features are split into small services that talk over HTTP (REST + JSON).

The old JavaFX app in `../src` is not changed. A new front end will come later and talk to the API gateway.

## How it fits together

```
                 ┌──────────────────────────┐
  client ──────► │  api-gateway  :8080      │  checks login token, sends request on
 (Postman,       └───┬──────────┬────────┬──┘
  front end)         │          │        │
          ┌──────────▼──┐ ┌─────▼──────┐ ┌▼───────────────┐
          │ user-service│ │movie-service│ │booking-service │──► asks movie-service
          │   :8081     │ │   :8082     │ │    :8083       │    "does movie X exist?"
          └──────┬──────┘ └─────┬───────┘ └───────┬────────┘
                 │              │                 │
            users_db        movies_db        bookings_db      (one MySQL server,
                                                               a separate database
                                                               and login per service)
```

| Service | What it does | Old code it replaces |
|---|---|---|
| **api-gateway** | The only public entry point (port 8080). Sends each request to the right service. Checks the JWT login token and tells services who is calling. | — |
| **user-service** | Sign up, login (gives a JWT token), change and forgot password, manager creates/edits/deletes admins | `LoginpanelController`, `ManagerpanelController` (admin part), user parts of `DBmodels` |
| **movie-service** | Movie list, add/edit/delete movies, poster upload/download | `AdminPanelController` (movie part), movie parts of `DBmodels` |
| **booking-service** | Buy tickets, my bookings / latest receipt, all bookings for staff, sales summary for the dashboard | `Userpanelcontroller`, booking parts of `DBmodels` |

**Key rules**
- Each service owns its own data. No service reads another service's database. When booking-service needs a movie's title, it **asks movie-service over HTTP**.
- Only the gateway is open to the outside. Services trust the `X-User-Name` / `X-User-Role` headers because only the gateway can reach them, and the gateway removes any such headers that callers send.
- A booking keeps a copy of the movie title, customer name and prices, so old receipts stay correct even if a movie is renamed or prices change.

## Run it

You need **Docker** (with Docker Compose).

```bash
cd backend
docker compose up --build
```

The first build downloads a lot and takes a few minutes. When it's ready, the API is at **http://localhost:8080**.

- A **manager** account is created automatically: `manager` / `manager123`.
- **8 sample movies** are loaded with posters from `../images`.
- To change passwords, the JWT secret, prices and so on: `cp .env.example .env`, then edit `.env`. **Change `JWT_SECRET` and all passwords before using this anywhere real.**

Stop it with `docker compose down`. Add `-v` to also wipe the databases and posters.

### Test it

- **Quick check:** with the stack running, `./scripts/smoke-test.sh` runs 24 checks covering every main flow (needs `curl` and `jq`).
- **By hand:** import `postman/movie-booking.postman_collection.json` into Postman. The login requests save the token for you automatically.
- **Automated tests** (no Docker or MySQL needed, they use an in-memory database): `mvn test`

### Run a service without Docker

Each service is a normal Spring Boot app (Java 21, Maven), e.g. `mvn -pl movie-service spring-boot:run`. It expects MySQL on `localhost:3306` with the databases and logins from `docker/mysql/01-create-databases.sh`. All settings can be changed with environment variables (see each `application.yml`).

## The API

All requests go to `http://localhost:8080`. Send the token from login as `Authorization: Bearer <token>`.
Errors always look like `{"status": 400, "error": "Bad Request", "message": "..."}`.

### Accounts — user-service

| Method & path | Who | What |
|---|---|---|
| `POST /api/auth/register` | anyone | Sign up as a customer. `{username, email, password, fullName}` |
| `POST /api/auth/login` | anyone | `{username, password, role?}` → `{token, role, fullName, ...}`. `role` (USER/ADMIN/MANAGER) is optional; if sent, it must match, like the old login screen. |
| `POST /api/auth/forgot-password` | anyone | `{username, email, newPassword}`. The email must match the account. |
| `GET /api/users/me` | logged in | Your own profile |
| `PUT /api/users/me/password` | logged in | `{currentPassword, newPassword}` |
| `GET /api/admins` | manager | List admins |
| `GET /api/admins/{username}` | manager | One admin |
| `POST /api/admins` | manager | Create admin. Same body as register. |
| `PUT /api/admins/{username}` | manager | `{email, fullName, password?}`. Leave out password to keep it. |
| `DELETE /api/admins/{username}` | manager | Delete admin |

### Movies — movie-service

| Method & path | Who | What |
|---|---|---|
| `GET /api/movies?search=&genre=` | anyone | List movies (optional search by title or genre) |
| `GET /api/movies/{id}` | anyone | One movie |
| `GET /api/movies/{id}/poster` | anyone | The poster image |
| `GET /api/movies/count` | anyone | `{count}` |
| `POST /api/movies` | admin | `{title, genre, releaseDate: "2024-01-31", durationMinutes}` |
| `PUT /api/movies/{id}` | admin | Same body |
| `DELETE /api/movies/{id}` | admin | Delete movie and its poster |
| `PUT /api/movies/{id}/poster` | admin | Upload poster: `multipart/form-data`, field `file`, .jpg/.jpeg/.png, max 5 MB |

### Bookings — booking-service

| Method & path | Who | What |
|---|---|---|
| `GET /api/bookings/prices` | anyone | `{premium: 25.00, normal: 15.00, maxTicketsPerType: 10}` |
| `POST /api/bookings` | customer | `{movieId, premiumTickets, normalTickets}`. Total is worked out on the server. |
| `GET /api/bookings/me` | logged in | All your bookings, newest first |
| `GET /api/bookings/me/latest` | logged in | Your latest receipt |
| `GET /api/bookings/{id}` | owner, admin, manager | One booking |
| `GET /api/bookings?movieId=` | admin, manager | All bookings |
| `GET /api/bookings/summary` | admin, manager | Dashboard: total bookings, tickets sold, revenue, number of movies |

### Example with curl

```bash
# log in and keep the token
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"manager","password":"manager123"}' | jq -r .token)

# use it
curl -s localhost:8080/api/bookings/summary -H "Authorization: Bearer $TOKEN"
```

## What changed compared with the old app

| Old app | New backend |
|---|---|
| Database address, username and password written in the code | Set with environment variables / `.env` |
| One shared database for everything | A separate database and login per service |
| No script to create the tables | Flyway creates the tables automatically (`src/main/resources/db/migration`) |
| SHA-256 password hashes, no salt | BCrypt (salted, slow on purpose, much harder to crack) |
| Forgot password needed only a username | Needs the matching email too |
| Anyone could book 0 tickets or with no movie picked | Server checks the movie exists, at least 1 ticket, at most 10 per type |
| Prices ($25 / $15) hard-coded in the screen | Set in config, total worked out on the server |
| Posters saved as file paths from one person's PC | Uploaded to the server and served at `/api/movies/{id}/poster` |
| Role checks only by which screen opened | Every request is checked on the server (JWT + role) |

## Folder layout

```
backend/
├── pom.xml                  parent Maven build (Spring Boot 3.3, Java 21)
├── docker-compose.yml       starts MySQL + all services
├── Dockerfile               one Dockerfile for all services (--build-arg SERVICE=...)
├── .env.example             settings to copy into .env
├── docker/mysql/            creates the three databases and logins
├── scripts/smoke-test.sh    end-to-end check against the running stack
├── postman/                 Postman collection
├── api-gateway/
├── user-service/
├── movie-service/
└── booking-service/
```

Each service has the usual Spring layout: `web/` (controllers), `service/` (logic), `repository/` (database), `model/` (tables), `dto/` (request and response bodies), `error/` (error replies).
