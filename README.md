# QueueSense

[![CI](https://github.com/omarbarhoumii10-oss/queuesense/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/omarbarhoumii10-oss/queuesense/actions/workflows/ci.yml)

Know how busy a place is before you go.

QueueSense shows, in real time, how crowded everyday places are (pharmacies, post offices, banks, university restaurants) and predicts how the queue will evolve over the next hours.

## The problem

Large chains sometimes publish "popular times", but small local businesses have nothing. People walk to the post office or the pharmacy, find a 30-minute queue, and leave or wait. Shop owners get rush peaks they can't smooth out.

QueueSense gives both sides a shared view:

- **Visitors** check the current wait and the forecast, then pick a better time.
- **Shop owners** report their queue in a few taps and see their own busy patterns.

## Planned architecture

```
┌──────────────────────┐      REST/JSON      ┌──────────────────────────┐
│ React + Leaflet map  │ ──────────────────► │ Spring Boot API (Java 17)│
│ (frontend, later)    │ ◄────────────────── │  controllers / services  │
└──────────────────────┘                     └────────────┬─────────────┘
                                                          │ JPA
                                             ┌────────────▼─────────────┐
                                             │       PostgreSQL         │
                                             └────────────┬─────────────┘
                                                          │ history
                                             ┌────────────▼─────────────┐
                                             │ Prediction module (later)│
                                             └──────────────────────────┘
```

Everything runs locally with Docker Compose.

## Tech stack

| Layer      | Technology                         |
|------------|------------------------------------|
| Backend    | Java 17, Spring Boot (Web, Data JPA) |
| Database   | PostgreSQL                         |
| Tests      | JUnit 5                            |
| Build      | Maven                              |
| Containers | Docker, Docker Compose             |
| Frontend   | React + Leaflet (planned)          |
| Prediction | Forecasting model (planned)        |

## Run with Docker Compose

Requirements: Docker Desktop (or Docker Engine with Compose v2).

```bash
cp .env.example .env      # then set your own POSTGRES_PASSWORD
docker compose up --build
```

This starts two containers:

| Service    | Image                         | Port   |
|------------|-------------------------------|--------|
| `postgres` | `postgres:16-alpine`          | `5432` |
| `api`      | built from the `Dockerfile`   | `8080` |

The API waits until PostgreSQL is healthy, then Flyway creates the tables on first start. Data is kept in the `postgres-data` volume across restarts.

Check that the app is up:

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

Useful commands:

```bash
docker compose up --build -d   # run in the background
docker compose logs -f api     # follow the API logs
docker compose down            # stop (data is kept)
docker compose down -v         # stop and delete the database volume
```

On Windows PowerShell 5.1, `curl` is an alias for `Invoke-WebRequest`: use `curl.exe` for the examples below.

## Development

Requirements: JDK 17 and Maven.

```bash
mvn test
```

Tests use an in-memory H2 database and the same Flyway migrations, so no PostgreSQL is needed. To run the app outside Docker, start only the database with `docker compose up -d postgres`, set `DB_PASSWORD` to the `POSTGRES_PASSWORD` of your `.env`, then run `mvn spring-boot:run`. Connection settings come from `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`; their defaults are in `application.properties`.

Schema changes go in a new file in `src/main/resources/db/migration` (`V2__...sql`, `V3__...sql`). Never edit a migration that has already been merged.

## REST API

| Method | Endpoint | Description | Success |
|--------|----------|-------------|---------|
| GET  | `/api/places` | List places. Optional filters: `?type=PHARMACY`, `?search=poste` | 200 |
| GET  | `/api/places/{id}` | One place with its current occupancy (latest report, or `null`) | 200 |
| POST | `/api/places` | Create a place | 201 + `Location` header |
| GET  | `/api/places/{id}/reports` | The 10 most recent reports, newest first | 200 |
| POST | `/api/places/{id}/reports` | Report how crowded a place is | 201 |

Place types: `PHARMACY`, `POST_OFFICE`, `BANK`, `UNIVERSITY_RESTAURANT`, `ADMINISTRATION`, `OTHER`.
Occupancy levels: `EMPTY`, `LOW`, `MODERATE`, `BUSY`, `PACKED`.

Create a place:

```bash
curl -X POST http://localhost:8080/api/places \
  -H "Content-Type: application/json" \
  -d '{"name": "Pharmacie Centrale", "type": "PHARMACY", "latitude": 36.8065, "longitude": 10.1815, "address": "12 Rue de Rome"}'
```

Report the queue:

```bash
curl -X POST http://localhost:8080/api/places/1/reports \
  -H "Content-Type: application/json" \
  -d '{"occupancyLevel": "BUSY"}'
```

Errors always use the same JSON shape. Unknown id gives 404, invalid input gives 400:

```json
{
  "timestamp": "2026-12-22T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/places",
  "fieldErrors": [
    { "field": "latitude", "message": "must be less than or equal to 90.0" }
  ]
}
```

## Roadmap

Each step is developed on its own branch and merged through a pull request.

- [x] Project setup: Maven, Spring Boot skeleton, README
- [x] Domain model: `Place` and `QueueReport` JPA entities
- [x] REST API: list, read and create places; submit and read queue reports
- [x] Validation and error handling
- [ ] Unit and integration tests
- [x] Docker and Docker Compose (API + PostgreSQL)
- [x] Database migrations (Flyway)
- [ ] Real-time updates (WebSocket or SSE)
- [ ] Frontend: React + Leaflet map
- [ ] Busy-hours statistics per place
- [ ] Queue prediction model
- [ ] CI with GitHub Actions
- [ ] Deployment
