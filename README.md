# FitTracker Backend

REST API for FitTracker. Built as a single-tenant personal fitness tracker today,
architected so that multi-tenant gym management (organizations, trainers, members,
receptionists, nutritionists) can be layered on without rewriting the data model
or the auth flow.

## Stack

Java 21 &middot; Spring Boot 3.3 &middot; Spring Security 6 &middot; Spring Data JPA &middot; PostgreSQL 16 &middot; Flyway &middot; MapStruct &middot; Lombok &middot; JJWT &middot; springdoc-openapi

## Running locally

The stack is a three-layer dependency chain. Each layer only starts if the one below it is
already up, so start them bottom-up:

```
Spring Boot app   :8080   started by you, every time
      ↓ requires
Postgres container :5432   restarts itself — but only once the daemon is up
      ↓ requires
Docker daemon             does NOT auto-start after a reboot unless you enable it
```

### One-time setup

1. **Install JDK 21.** The project targets Java 21, and parts of the test suite will not run on a
   much newer JVM — Mockito's bytecode agent fails with `Mockito cannot mock this class`
   (confirmed on JDK 26).

   ```bash
   brew install openjdk@21
   ```

   Homebrew JDKs are keg-only, so this does *not* become your default `java`. Add to `~/.zshrc`:

   ```bash
   export JAVA_HOME=/opt/homebrew/opt/openjdk@21
   export PATH="$JAVA_HOME/bin:$PATH"
   ```

   Verify with `java -version` and `mvn -version` — both must report 21.

2. **Install Docker Desktop**, and enable
   *Settings → General → Start Docker Desktop when you sign in to your computer*. Without this
   you have to start it by hand after every reboot before anything else will work.

3. **Create your `.env`.**

   ```bash
   cp .env.example .env
   openssl rand -base64 64        # paste into JWT_SECRET
   ```

### Every session

1. **Confirm Docker is running.** If it isn't, start it (macOS: `open -a Docker`) and wait for
   the whale icon to stop animating.

   ```bash
   docker info > /dev/null && echo "daemon up"
   ```

2. **Start Postgres** and wait for the healthcheck to pass. `up -d` returns before the database
   is ready to accept connections, so don't skip the wait — starting the app too early is the
   most common cause of a failed boot.

   ```bash
   docker compose --env-file .env up postgres -d
   until [ "$(docker inspect -f '{{.State.Health.Status}}' fittracker-postgres)" = "healthy" ]; do sleep 1; done
   docker compose ps              # want: fittracker-postgres  ...  (healthy)
   ```

3. **Start the API.** Either from the command line:

   ```bash
   set -a && . ./.env && set +a   # load .env into the environment
   mvn spring-boot:run
   ```

   ...or from your IDE's run configuration for `FitTrackerBackendApplication`. Note that an IDE
   run config does **not** read `.env` — without extra setup the app falls back to the defaults
   in `application.yml`, including a placeholder `JWT_SECRET`. That is fine locally; to load the
   real values, add them under *Run → Edit Configurations → Environment variables*.

   Startup is healthy when the log shows Flyway validating and then:

   ```
   Successfully validated 9 migrations
   Tomcat started on port 8080 (http)
   Started FitTrackerBackendApplication in 2.4 seconds
   ```

4. **Check it.** Swagger UI is the fastest way in:

   ```bash
   curl -s localhost:8080/actuator/health      # {"status":"UP"}
   open http://localhost:8080/swagger-ui.html
   ```

   To exercise a protected endpoint: call `POST /api/v1/auth/register`, copy the `accessToken`
   out of the response, click **Authorize**, paste it, then call `GET /api/v1/users/me`.

### Everything in one command

To run Postgres *and* the API in Docker together, skipping the local JDK entirely:

```bash
docker compose --env-file .env up --build
```

Slower to iterate on — every code change needs a rebuild — but it is the closest thing to how
the app runs in production.

### Troubleshooting

The first two both report "connection refused" — the **port number tells you which layer died**.

| Symptom | Cause | Fix |
| --- | --- | --- |
| `ERR_CONNECTION_REFUSED` in the browser on `:8080` | The app is not running. Nothing is listening. | Start the app. `lsof -i :8080` to confirm. |
| App boots, then `Connection to localhost:5432 refused` (ten `HikariPool-1 - Starting...` lines, then `BeanCreationException`) | Postgres is unreachable. | `docker compose ps`; start Docker, then Postgres. |
| `Cannot connect to the Docker daemon at unix://...docker.sock` | Docker Desktop is not running. | `open -a Docker`, wait, retry. |
| `no configuration file provided: not found` | You are in the wrong directory. | `cd` to the repo root, where `docker-compose.yml` lives. |
| Container exits with code 0 seconds after starting | Docker Desktop restarted its engine, usually a self-update. | Wait for it to settle, then bring Postgres up again. |
| `Mockito cannot mock this class` in `mvn test` | Running on a JDK newer than 21. | Point `JAVA_HOME` at JDK 21. |
| Port 5432 already allocated | A local Postgres is running outside Docker. | `lsof -i :5432`, stop it, or change the host port in `docker-compose.yml`. |
| `Schema-validation: missing table` on boot | Entities and schema disagree. | Check that every migration applied: `SELECT * FROM flyway_schema_history`. |
| `AuthFlowIntegrationTest` (or any Testcontainers test) fails with `Could not find a valid Docker environment` / a stub `{"ServerVersion":""}` response, even though `docker info` on the CLI works | Docker Desktop's socket answered before its backend fully warmed up — the CLI's own info call can succeed while the same call from Java gets a degraded stub. | Wait a few seconds and re-run; if it recurs, `docker run --rm postgres:16-alpine echo ok` as a sanity check that the daemon can actually run containers before blaming the test. |
| `HttpRetryException: cannot retry due to server authentication, in streaming mode` in an integration test | A JDK `HttpURLConnection` bug: it cannot handle a 401 response to a POST whose body it already streamed — unrelated to your code. | Already worked around in `AbstractIntegrationTest`, which swaps `TestRestTemplate` onto Apache HttpClient5. If you hit this in a new test class, make sure it extends that base class. |
| A second `@SpringBootTest` integration class times out after ~30s per test with `Connection to localhost:PORT refused`, while the first class in the run passed fine | Already fixed, but know the cause if it recurs on a new base class: Testcontainers' `@Container` annotation stops a `static` field's container in `afterAll` — once per *class*, even though the field is shared. The second class inherits a reference to an already-stopped container. | `AbstractIntegrationTest` starts the container by hand in a `static` initializer instead (the documented "singleton container" pattern) — extend it rather than rolling a new base class with `@Container` on the shared field. |
| `mvn test` fails to compile with `incompatible types`, `cannot find symbol`, or `Unresolved compilation problems` naming a class that is plainly fine in your editor — especially a MapStruct `*Impl` or a class you haven't touched | **VS Code's Java extension (`redhat.java`, Eclipse JDT Language Server) writes its own compiled `.class` files into the same `target/classes` Maven uses**, and can race a `mvn` invocation running at the same time. Its output for a type it fails to resolve is a corrupt stub: real methods, but a dropped `implements` clause or a bogus package-less field type (`LMealRepository;` instead of the real binary name) — the unmistakable fingerprint is the literal string `Unresolved compilation problems` sitting in the compiled class's constant pool (`javap -v` the `.class` and grep for it). Maven's own compiler never produces this; only ECJ's error-recovery mode does. | Find the PID (`ps aux \| grep jdt.ls.core`) and `kill` it, then immediately run `mvn clean test` — VS Code respawns the language server automatically after a few seconds, so the build needs to run in that window. No project setting to fix permanently; this is inherent to editing Java in VS Code while also building from the terminal. |

### Useful commands

```bash
mvn test                              # full suite: unit tests + Testcontainers integration tests
mvn test -Dtest=JwtServiceTest        # one unit test class, while iterating
mvn test -Dtest=AuthFlowIntegrationTest  # the real-Postgres auth flow (needs Docker running)
mvn test -Dtest=ExerciseAuthorizationIntegrationTest  # role-based access control, real JWTs
mvn clean compile                     # regenerate Lombok + MapStruct sources
docker compose logs postgres -f       # follow the database log
docker compose stop                   # stop, keeping data
docker compose down -v                # DESTROY the volume and re-run every migration
```

Inspect the database directly — worth doing while learning, to watch rows appear as you call
the API:

```bash
docker exec -it fittracker-postgres psql -U fittracker -d fittracker
# \dt              list tables
# \d users         describe a table
# \q               quit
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

`RefreshTokenCleanupJob` runs daily at 03:00 and deletes rows that are expired, or that were
revoked more than a day ago — `refresh_tokens` never grows without bound just from normal
login/refresh/logout traffic.

## Multi-tenancy readiness

`users.organization_id` exists today as a nullable, unused column. When gyms ship, the
migration is additive: create `organizations`, backfill `organization_id`, make it `NOT NULL`,
add the FK. No existing table is redesigned. `Role` is a plain enum today; evolving it into a
`roles` / `permissions` table pair is a mechanical data migration, not a redesign — controllers
and services already depend on `JwtUserPrincipal.role()`, not on any particular storage shape.
