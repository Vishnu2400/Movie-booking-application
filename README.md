# ITMD_510_project_FA23

## Versions

| Version | What it is | Where |
|---|---|---|
| **v1.0.0** | The original JavaFX desktop app (monolith). Screens talk straight to one MySQL database. | `src/` |
| **v2.0.0** | Microservices backend: an API gateway plus user, movie and booking services, each with its own database | `backend/` |

See [CHANGELOG.md](CHANGELOG.md) for what changed between them.

## Microservices backend

A new REST backend lives in [`backend/`](backend/). It splits the app into an API gateway plus user, movie and booking services, each with its own database. It runs with `docker compose up --build`. See [`backend/README.md`](backend/README.md) for how it works and the full API list.

The JavaFX desktop app in `src/` is the original version and has not been changed yet.
