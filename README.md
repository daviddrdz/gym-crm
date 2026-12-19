# Gym CRM

Gym CRM module built with **Spring Boot 4**, **Hibernate ORM 7** and **Spring Security** (JWT), using **PostgreSQL** as the database.
It manages trainee and trainer profiles, their trainings and the trainee-trainer assignments.

## Requirements

- **JDK 17** or newer
- **Maven 3.9+**
- **Docker** (to run PostgreSQL)

## 1. Start the database

Run PostgreSQL in a Docker container (one line, works in PowerShell and Bash):

```bash
docker run --name gymcrm-db -e POSTGRES_DB=gymcrm -e POSTGRES_USER=gymcrm -e POSTGRES_PASSWORD=gymcrm -p 5432:5432 -d postgres:17
```

Check that it is running:

```bash
docker ps
```

Useful commands:

| Action | Command |
|---|---|
| Stop the database | `docker stop gymcrm-db` |
| Start it again | `docker start gymcrm-db` |
| Delete it (and its data) | `docker rm -f gymcrm-db` |

The schema is created by **Flyway** from `src/main/resources/db/migration` when the application starts, and the training types are seeded on the first run.

> The credentials above and the default JWT secret of the `local` profile are for local development only.

> Databases created before the Security task store plain-text passwords, which no longer work.
> Recreate the database (`docker rm -f gymcrm-db` and the `docker run` above) and register the users again.

## 2. Run the application

From the IDE, run `com.davidrdz.gymcrm.GymCrmApplication`. Or with Maven:

```bash
mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

## Configuration

| Setting | Where | Default |
|---|---|---|
| Active profile | environment variable `SPRING_PROFILES_ACTIVE` | `local` |
| HTTP port | environment variable `SERVER_PORT` | `8080` |
| Database (local profile) | `application-local.properties` (`spring.datasource.*`) | `jdbc:postgresql://localhost:5432/gymcrm`, user `gymcrm` |
| Database password (local profile) | environment variable `DB_PASSWORD` | `gymcrm` |
| Database (dev, stg, prod) | environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | none, required |
| JWT signing secret | environment variable `JWT_SECRET` (at least 32 characters) | `local`: a development-only value. dev, stg, prod: none, required |
| Token lifetime | `security.jwt.expiration` | `30m` |
| Failed logins before blocking | `security.login.max-attempts` | `3` |
| Block duration | `security.login.block-duration` | `5m` |
| Allowed CORS origins | environment variable `CORS_ALLOWED_ORIGINS` (comma separated) | `local`: `http://localhost:3000,http://localhost:5173`. dev, stg, prod: none, required |
| Training types seeded on startup | `training.types` in `application.properties` | `Fitness,Yoga,Zumba,Stretching,Resistance` |

Generate a secret for a shared environment with `openssl rand -base64 48`.

## Security

### Authentication flow

1. **Register** (public). The response contains the generated `username`, the generated `password` (shown only once) and a `token`.
2. **Log in** (public) with the username and password to get a new `token`.
3. Send the token in every other request: `Authorization: Bearer <token>`.
4. **Log out** to revoke the token before it expires.

```bash
# 1. Register (returns username, password and token)
curl -X POST http://localhost:8080/api/v1/trainees \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Ana","lastName":"Lopez"}'

# 2. Log in
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"Ana.Lopez","password":"<generated password>"}'

# 3. Use the token
curl http://localhost:8080/api/v1/trainees/Ana.Lopez -H "Authorization: Bearer <token>"

# 4. Log out
curl -X POST http://localhost:8080/api/v1/auth/logout -H "Authorization: Bearer <token>"
```

In PowerShell use `curl.exe` and keep the JSON in single quotes.

## Endpoints

Base path: `/api/v1`

| # | Method | Path | Auth | Success |
|---|---|---|---|---|
| 1 | `POST` | `/trainees` | Public | `201 Created` + `Location` (username, password, token) |
| 2 | `POST` | `/trainers` | Public | `201 Created` + `Location` (username, password, token) |
| 3 | `POST` | `/auth/login` | Public | `200` (token); `401` wrong credentials; `429` blocked |
| 4 | `POST` | `/auth/logout` | Bearer | `200` (always; revokes the token) |
| 5 | `PUT` | `/users/{username}/password` | Bearer | `200` |
| 6 | `GET` | `/trainees/{username}` | Bearer | `200` |
| 7 | `PUT` | `/trainees/{username}` | Bearer | `200` |
| 8 | `DELETE` | `/trainees/{username}` | Bearer | `200` (trainings are deleted in cascade) |
| 9 | `GET` | `/trainers/{username}` | Bearer | `200` |
| 10 | `PUT` | `/trainers/{username}` | Bearer | `200` (specialization is read only) |
| 11 | `GET` | `/trainees/{username}/available-trainers` | Bearer | `200` (active, not assigned) |
| 12 | `PUT` | `/trainees/{username}/trainers` | Bearer | `200` (replaces the whole list) |
| 13 | `GET` | `/trainees/{username}/trainings?periodFrom&periodTo&trainerName&trainingType` | Bearer | `200` |
| 14 | `GET` | `/trainers/{username}/trainings?periodFrom&periodTo&traineeName` | Bearer | `200` |
| 15 | `POST` | `/trainings` | Bearer | `200` |
| 16 | `PATCH` | `/trainees/{username}/status` | Bearer | `200` (409 if already in that status) |
| 17 | `PATCH` | `/trainers/{username}/status` | Bearer | `200` (409 if already in that status) |
| 18 | `GET` | `/training-types` | Bearer | `200` |

Dates use the ISO format `yyyy-MM-dd`, both in JSON bodies and in query parameters. Training durations are in minutes.

## Environment profiles

The application uses Spring Profiles to separate configuration by environment. The default active profile is `local`.

| Profile | Use | `ddl-auto` | Log level | Configuration |
|---|---|---|---|---|
| `local` | Local development (Docker) | `validate` | `DEBUG` (+ SQL) | Fixed in `application-local.properties`; development-only defaults for the JWT secret and CORS origins |
| `dev` | Shared development environment | `validate` | `DEBUG` | Environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS` |
| `stg` | Staging | `validate` | `INFO` | Same environment variables |
| `prod` | Production | `validate` | `INFO` (root `WARN`) | Same environment variables |

The schema is managed by Flyway in every profile; Hibernate only validates it.

To activate a profile other than the default (with its environment variables set):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Logging

- Every `/api` request gets a **transaction id**: the client's `X-Transaction-Id` header when it is valid, otherwise a generated UUID. It is returned in the response and printed in every log line.
- Each REST call is logged once with method, path, request body, response status, response body and duration: `INFO` for 2xx/3xx, `WARN` for 4xx and `ERROR` for 5xx. Requests rejected by Spring Security (401, 403) and blocked logins (429) are logged too.
- **No sensitive data:** passwords and tokens are masked (`***`) in bodies and query strings, the `Authorization` header is never logged, and the DTOs that carry secrets mask them in `toString`.
- Security events: successful login (`INFO`), failed login (`WARN`), user blocked (`WARN`), logout (`INFO`) and password change (`INFO`).

## Monitoring (Actuator)

The application exposes monitoring endpoints under `/actuator`. `health` is public; the others need a valid token.

| Endpoint | What it shows |
|---|---|
| `GET /actuator/health` | Overall application status and the status of its components |
| `GET /actuator/info` | Build metadata |
| `GET /actuator/metrics` | List of available metrics |
| `GET /actuator/prometheus` | Metrics in Prometheus format |

### Custom health indicators

| Component | `DOWN` when... |
|---|---|
| `trainingTypeCatalog` | No `TrainingType` has been seeded |
| `activeTrainers` | No trainer is active in the system (also on a fresh database, until the first trainer is registered) |

### Business metrics

| Metric | Type | What it measures |
|---|---|---|
| `gymcrm.trainings.created` | Counter | Trainings created since the application started |
| `gymcrm.trainers.active` | Gauge | Currently active trainers |

To see them (use a token obtained from the login endpoint):

```bash
curl localhost:8080/actuator/prometheus -H "Authorization: Bearer <token>" | grep gymcrm
```

## Tests and coverage

```bash
mvn clean verify
```

Runs the unit and integration tests (H2 in memory, Flyway disabled) and checks that line coverage is at least 80 %. The report is generated in `target/site/jacoco/index.html`.