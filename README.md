# FitTracker Backend

REST API for FitTracker. Built as a single-tenant personal fitness tracker today,
architected so that multi-tenant gym management (organizations, trainers, members,
receptionists, nutritionists) can be layered on without rewriting the data model
or the auth flow.

## Stack

Java 21 &middot; Spring Boot 3.3 &middot; Spring Security 6 &middot; Spring Data JPA &middot; PostgreSQL 16 &middot; Flyway &middot; MapStruct &middot; Lombok &middot; JJWT &middot; springdoc-openapi

## Running locally

1. Copy `.env.example` to `.env` and fill in real values (at minimum, generate a `JWT_SECRET`: `openssl rand -base64 64`).
2. Start Postgres and the API together:

   ```bash
   docker compose --env-file .env up --build
   ```

   The API is available at `http://localhost:8080`, Swagger UI at `http://localhost:8080/swagger-ui.html`.

3. To run the API from your IDE instead (against the Dockerized Postgres only):

   ```bash
   docker compose --env-file .env up postgres -d
   export $(cat .env | xargs) && mvn spring-boot:run
   ```

## Database migrations

Schema is owned entirely by Flyway (`src/main/resources/db/migration`). Hibernate runs with
`ddl-auto: validate` — it will fail fast on startup if the schema and entities disagree, but it
will never generate or alter schema itself. To add a change, create a new
`V{n}__description.sql` file; never edit an already-applied migration.

## Authentication

- `POST /api/v1/auth/register` — creates a user, returns an access + refresh token pair.
- `POST /api/v1/auth/login` — validates credentials, returns a new token pair.
- `POST /api/v1/auth/refresh` — rotates a refresh token for a new pair. Reusing an
  already-rotated refresh token revokes every active session for that user (theft detection).
- `POST /api/v1/auth/logout` — revokes a refresh token.

Access tokens are short-lived (15 min default) stateless JWTs. Refresh tokens are opaque
random strings; only their SHA-256 hash is ever persisted, so a database leak does not leak
usable tokens.

## Multi-tenancy readiness

`users.organization_id` exists today as a nullable, unused column. When gyms ship, the
migration is additive: create `organizations`, backfill `organization_id`, make it `NOT NULL`,
add the FK. No existing table is redesigned. `Role` is a plain enum today; evolving it into a
`roles` / `permissions` table pair is a mechanical data migration, not a redesign — controllers
and services already depend on `JwtUserPrincipal.role()`, not on any particular storage shape.
