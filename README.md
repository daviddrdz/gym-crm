# Gym CRM

Gym CRM module built with **Spring Framework 7** and **Hibernate ORM 7**, using **PostgreSQL** as the database.
It manages trainee and trainer profiles, their trainings and the trainee–trainer assignments.

## Requirements

- **JDK 17** or newer
- **Maven 3.9+**
- **Docker** (to run PostgreSQL)

## Start the database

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
