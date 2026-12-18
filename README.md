# Gym CRM

Gym CRM module built with **Spring Framework 7** and **Hibernate ORM 7**, using **PostgreSQL** as the database.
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

Hibernate creates or updates the tables automatically on startup, and the training types are seeded on the first run.

## 2. Run the application

From the IDE, run `com.davidrdz.gymcrm.GymCrmApplication`. Or with Maven:

```bash
mvn compile exec:java "-Dexec.mainClass=com.davidrdz.gymcrm.GymCrmApplication"
```

The API listens on `http://localhost:8080`.

## Configuration

| Setting | Where | Default |
|---|---|---|
| HTTP port | environment variable `SERVER_PORT` | `8080` |
| Database URL and user | `src/main/resources/application.properties` (`db.url`, `db.username`) | `jdbc:postgresql://localhost:5432/gymcrm`, `gymcrm` |
| Database password | environment variable `DB_PASSWORD` | `gymcrm` |
| Training types seeded on startup | `training.types` in `application.properties` | `Fitness,Yoga,Zumba,Stretching,Resistance` |


## Endpoints

Base path: `/api/v1`

| # | Method | Path | Auth | Success |
|---|---|---|---|---|
| 1 | `POST` | `/trainees` | Public | `201 Created` + `Location` |
| 2 | `POST` | `/trainers` | Public | `201 Created` + `Location` |
| 3 | `GET` | `/auth/login` | Basic | `200` |
| 4 | `PUT` | `/users/{username}/password` | Basic | `200` |
| 5 | `GET` | `/trainees/{username}` | Basic | `200` |
| 6 | `PUT` | `/trainees/{username}` | Basic | `200` |
| 7 | `DELETE` | `/trainees/{username}` | Basic | `200` (trainings are deleted in cascade) |
| 8 | `GET` | `/trainers/{username}` | Basic | `200` |
| 9 | `PUT` | `/trainers/{username}` | Basic | `200` (specialization is read only) |
| 10 | `GET` | `/trainees/{username}/available-trainers` | Basic | `200` (active, not assigned) |
| 11 | `PUT` | `/trainees/{username}/trainers` | Basic | `200` (replaces the whole list) |
| 12 | `GET` | `/trainees/{username}/trainings?periodFrom&periodTo&trainerName&trainingType` | Basic | `200` |
| 13 | `GET` | `/trainers/{username}/trainings?periodFrom&periodTo&traineeName` | Basic | `200` |
| 14 | `POST` | `/trainings` | Basic | `200` |
| 15 | `PATCH` | `/trainees/{username}/status` | Basic | `200` (409 if already in that status) |
| 16 | `PATCH` | `/trainers/{username}/status` | Basic | `200` (409 if already in that status) |
| 17 | `GET` | `/training-types` | Basic | `200` |

Dates use the ISO format `yyyy-MM-dd`, both in JSON bodies and in query parameters. Training durations are in minutes.

## Environment profiles

The application uses Spring Profiles to separate configuration by environment. The default active profile is `local`.

| Profile | Use | `ddl-auto` | Database configuration |
|---|---|---|---|
| `local` | Local development (Docker) | `update` | Fixed in `application-local.properties` |
| `dev` | Shared development environment | `update` | Environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) |
| `stg` | Staging | `validate` | Environment variables |
| `prod` | Production | `validate` | Environment variables |

To activate a profile other than the default:

```bash
SPRING_PROFILES_ACTIVE=dev java -jar target/gym-crm-1.0-SNAPSHOT.jar
```

Or with Maven:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Monitoring (Actuator)

The application exposes monitoring endpoints under `/actuator`.

| Endpoint | What it shows |
|---|---|
| `GET /actuator/health` | Overall application status and the status of its components |
| `GET /actuator/info` | Build metadata |
| `GET /actuator/metrics` | List of available metrics |
| `GET /actuator/prometheus` | Metrics in Prometheus format|

### Custom health indicators

| Component | `DOWN` when... |
|---|---|
| `trainingTypeCatalog` | No `TrainingType` has been seeded |
| `activeTrainers` | No trainer is active in the system |

### Business metrics

| Metric | Type | What it measures |
|---|---|---|
| `gymcrm.trainings.created` | Counter | Trainings created since the application started |
| `gymcrm.trainers.active` | Gauge | Currently active trainers |
