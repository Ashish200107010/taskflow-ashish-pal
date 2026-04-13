# TaskFlow

## 1. Overview

TaskFlow is a **backend-only** assignment: a **REST API** for task management with **JWT authentication**, **PostgreSQL** persistence, and **SQL migrations**. Users register and log in, create **projects**, and manage **tasks** (status, priority, assignee, due date) within a project.

**Tech stack**

| Area | Choice |
|------|--------|
| API | Java 17, Spring Boot 3.2, Spring Security, Spring Data JPA |
| Auth | JWT (HMAC-SHA256), BCrypt for password hashes |
| Database | PostgreSQL 16 |
| Migrations | [golang-migrate](https://github.com/golang-migrate/migrate) (`migrate/migrate` Docker image) |
| Layout | **Monorepo**: Spring Boot under **`backend/`**; **`docker-compose.yml`** at repo root orchestrates Postgres → migrate → seed → API |
| Container | Multi-stage **`backend/Dockerfile`** |

---

## 2. Architecture Decisions

- **Package layout (`internal.*`)** — Keeps application code organized; common for Spring Boot services.
- **JWT in `Authorization: Bearer`** — Stateless API; fits mobile/SPA clients we might add later.
- **Schema via SQL migrations, not `ddl-auto: update`** — `ddl-auto: validate` ensures the running app matches versioned SQL.
- **Optional filters on tasks** — Query params for status/assignee; enums validated in the service layer.
- **CORS** — Configurable via `APP_CORS_ORIGINS` for optional browser-based API testing (Postman/curl do not need CORS).
- **Seed password hashing** — Seed SQL uses PostgreSQL **`crypt('password123', gen_salt('bf', 10))`** so the **database never stores plaintext** passwords.
- **No React/Vite in this repo** — Scoped for a **backend engineer** role; delivery is the API, migrations, Docker, and docs.
- **What we left out** — Refresh tokens, OAuth2, email verification, rate limiting, OpenAPI/Swagger UI (listed under “more time”).

---

## 3. Running locally (Docker only)

You need **Docker** and **Docker Compose** installed.

```bash
git clone https://github.com/Ashish200107010/taskflow-ashish-pal.git
cd taskflow-ashish-pal
cp .env.example .env OR copy .env.example .env
# Edit .env: set JWT_SECRET (32+ characters) and adjust Postgres vars if needed.
docker compose up --build
```

Work from the **repository root** (where `docker-compose.yml` lives). The Maven project is under **`backend/`** (`backend/pom.xml`, `backend/src/`).

**What runs automatically on first `docker compose up --build`:**

1. **Postgres** starts and becomes healthy.
2. **`migrate`** runs [golang-migrate](https://github.com/golang-migrate/migrate) and applies everything in `migrations/*.up.sql` (schema).
3. **`seed`** runs `psql -f` against [`scripts/seed_data.sql`](scripts/seed_data.sql) (test user + sample project + tasks).
4. **`api`** starts Spring Boot after seed finishes.

So you do **not** run migration or seed SQL by hand for the default Docker flow—Compose does it in order (`migrate` → `seed` → `api`).

---

## 4. Running migrations

Migrations run **automatically** on `docker compose up`: the `migrate` service runs **before** the API and applies everything under `migrations/` using **golang-migrate**.

**Manual run** (same as the container), if needed:

```bash
docker compose run --rm migrate -path /migrations -database "postgres://taskflow:secret@postgres:5432/taskflow?sslmode=disable" up
```

(Adjust user, password, db, host to match your `.env`.)

**Rollback one step** (example):

```bash
docker compose run --rm migrate -path /migrations -database "postgres://taskflow:secret@postgres:5432/taskflow?sslmode=disable" down 1
```

Down migrations live next to up migrations: `*.down.sql`.

---

## 5. Test credentials (seed user)

These credentials come directly from **[`scripts/seed_data.sql`](scripts/seed_data.sql)** (loaded by the **`seed`** service in `docker-compose.yml`). That file inserts:

- One user: email **`test@example.com`**, password checked as **`password123`** (stored as a **bcrypt hash** via PostgreSQL `crypt('password123', gen_salt('bf', 10))`—not plaintext in the database).
- One project and three tasks with statuses **`TODO`**, **`IN_PROGRESS`**, **`DONE`** (fixed UUIDs are in the SQL file if you want to call stats/tasks APIs against them).

| Field | Value |
|--------|--------|
| **Email** | `test@example.com` |
| **Password** | `password123` |

Example login:

```http
POST /api/auth/login
Content-Type: application/json

{"email":"test@example.com","password":"password123"}
```

Response includes `accessToken` (JWT). Use `Authorization: Bearer <token>` on protected routes.

If you change [`scripts/seed_data.sql`](scripts/seed_data.sql), update this table to match.

---

## 6. API reference

Import the Postman collection: [`docs/postman/TaskFlow.postman_collection.json`](docs/postman/TaskFlow.postman_collection.json). Set `baseUrl` to `http://localhost:8080` and paste the JWT into the `token` variable after login.

**Summary of endpoints**

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/api/health` | No | Liveness / basic status |
| POST | `/api/auth/register` | No | Register user |
| POST | `/api/auth/login` | No | Login, returns JWT |
| GET | `/api/projects` | Yes | Paginated project list (`?page=&limit=`) |
| POST | `/api/projects` | Yes | Create project |
| GET | `/api/projects/{id}` | Yes | Project with task summaries |
| GET | `/api/projects/{id}/stats` | Yes | Aggregated task counts |
| PATCH | `/api/projects/{id}` | Yes | Update project (owner only) |
| DELETE | `/api/projects/{id}` | Yes | Delete project (owner only) |
| GET | `/api/projects/{projectId}/tasks` | Yes | List tasks (`?page=&limit=&status=&assignee=`) |
| POST | `/api/projects/{projectId}/tasks` | Yes | Create task (owner only) |
| PATCH | `/api/tasks/{id}` | Yes | Update task (owner or creator) |
| DELETE | `/api/tasks/{id}` | Yes | Delete task (owner or creator) |

**Example responses**

- **Error:** `{ "code": "...", "message": "...", "timestamp": "..." }`
- **Login success:** `{ "accessToken": "<jwt>" }`
- **Validation error:** `code` often `VALIDATION_FAILED` with a readable `message`.

---


## Development without Docker (optional)

1. Start Postgres (e.g. `docker compose up postgres -d` or local install).
2. Copy `.env.example` → `.env` and set `JWT_SECRET` (32+ characters), `SPRING_DATASOURCE_*` for your DB.
3. Export variables into your shell or IDE run configuration (Spring Boot does **not** read `.env` files by default).
4. Apply migrations using the **manual** `migrate` command above (pointing at `localhost:5433` if using Compose Postgres only).
5. Run `psql` with `scripts/seed_data.sql` if you want seed data.
6. From **`backend/`**: `mvn spring-boot:run` (or from the repo root: `mvn -f backend/pom.xml spring-boot:run`).

---

## Repository layout

| Path | Purpose |
|------|---------|
| `backend/pom.xml` | Maven build |
| `backend/src/` | Spring Boot source |
| `backend/Dockerfile` | Multi-stage API image |
| `docker-compose.yml` | Postgres, migrate, seed, API |
| `migrations/` | golang-migrate `*.up.sql` / `*.down.sql` |
| `scripts/seed_data.sql` | Reviewer seed data |
| `docs/postman/` | Postman collection |
| `.env.example` | Required environment variables (copy to `.env`) |

---

## 7. What You'd Do With More Time

Honest reflection on tradeoffs and where quality could go next.

**Shortcuts / pragmatic choices**

- **Single long-lived JWT** — No refresh tokens or rotation; simpler for a demo API, but production clients usually need short access tokens plus refresh (or opaque sessions) and revocation story.
- **Seed via raw SQL** — Fast and reviewable for reviewers; a repeatable “dev fixtures” job or Flyway/Liquibase callbacks could align seeding with migrations in larger teams.
- **Integration tests on H2** — Keeps CI light and fast; full parity would add Testcontainers PostgreSQL for migration-level and SQL-dialect confidence.
- **Operational basics** — Structured logging fields, request IDs, metrics (Micrometer/Prometheus), and health/readiness split are sketched in spirit but not fully productized here.

**What I’d improve or add**

- **API contract** — OpenAPI 3 + Swagger UI (or springdoc) so clients and reviewers can explore and generate stubs.
- **Security hardening** — Rate limiting on auth routes, stricter CORS defaults, optional IP allowlists, and secrets from a vault in real deployments.
- **Auth evolution** — Refresh tokens, password reset flow, optional OAuth2/OIDC for “Sign in with Google,” email verification if we ever send mail.
- **Domain and resilience** — Pagination cursors for large task lists, optimistic locking on hot rows, idempotency keys for `POST` where it matters, clearer error codes for clients.
- **Observability** — Distributed tracing, slow-query logging, and dashboards on error rate and latency SLOs.

This section is intentionally candid: the shipped code is meant to be clear and runnable first; the list above is where I’d invest next once “works end-to-end” is settled.

