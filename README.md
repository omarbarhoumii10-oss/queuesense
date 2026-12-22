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
| Frontend   | React, Vite, React-Leaflet, Recharts |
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

## Frontend

The web app lives in `frontend/` (React + Vite, React-Leaflet with OpenStreetMap tiles, Recharts, lucide-react).

```bash
# 1. Backend with simulated history (in .env: SPRING_PROFILES_ACTIVE=simulator)
docker compose up --build

# 2. Frontend, in another terminal
cd frontend
cp .env.example .env      # VITE_API_URL=http://localhost:8080
npm install
npm run dev               # http://localhost:5173
```

The backend accepts browser calls from `http://localhost:5173` (CORS). For another origin, set `CORS_ALLOWED_ORIGINS`.

**Explore** (`/map`): map of places with colored pins, search, type filters and a detail panel with the forecast chart. A selected place is kept in the URL (`/map?place=5`), so the link can be shared.

What the map shows follows the backend's data honesty rules:

| Pin | Meaning |
|-----|---------|
| Solid color | A real report from the last 60 minutes |
| White with a colored ring | No recent report: typical level for this hour (predicted) |
| Grey | No recent report and not enough history: "No recent updates" |

**Report Occupancy**: the "Report occupancy" button of the detail panel opens a dialog with the five levels. It sends `POST /api/places/{id}/reports`; once the server has saved the report, the pin and the panel switch to "Observed · Reported just now" without a reload. The map also refreshes every minute, so reports from other people show up.

**Business Dashboard** (`/business?place=ID`): KPIs, occupancy trend and insights for one place, computed in the browser from `GET /patterns` and `GET /forecast`:

| Figure | How it is computed |
|--------|--------------------|
| Avg. occupancy | Mean typical score over the hours that have data, as an index from 0% (empty) to 100% (packed). Not a share of capacity |
| Peak hour | Busiest 2-hour window of a typical day |
| Busiest day | Day with the highest mean score |
| Occupancy trend | Typical level for each open hour of the week; hours without data stay a gap |
| Right now | Same observed / predicted rules as the map |

When a place has no history, every figure shows "Not enough data yet" instead of a number.

**Home** (`/`): hero with a live preview of the map (real pins from the API), "Why QueueSense" and roadmap.

**About** (`/about`) and **Pricing** (`/pricing`): product presentation (problem, how it works, data honesty, tech stack) and validation pricing plans. No payment is taken.

Frontend tests (`npm test`) cover the status rules, the report flow and the dashboard figures.

## REST API

| Method | Endpoint | Description | Success |
|--------|----------|-------------|---------|
| GET  | `/api/places` | List places. Optional filters: `?type=PHARMACY`, `?search=poste` | 200 |
| GET  | `/api/places/{id}` | One place with its current occupancy (latest real report, or `null`) | 200 |
| POST | `/api/places` | Create a place | 201 + `Location` header |
| GET  | `/api/places/{id}/reports` | The 10 most recent reports, newest first | 200 |
| POST | `/api/places/{id}/reports` | Report how crowded a place is | 201 |
| GET  | `/api/places/{id}/forecast` | Predicted occupancy for the next 8 hours, best time to go, confidence | 200 |
| GET  | `/api/places/{id}/patterns` | Typical week (7 days x 24 hours) for a busy-hours dashboard | 200 |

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

## Prediction

QueueSense predicts how crowded a place will be with a simple, explainable baseline. There is no machine learning yet: a Python ML service may replace it later, behind the same endpoint.

### How it works

1. **Group past reports into a typical week.** Each report from the last 8 weeks goes into one of 168 slots: (weekday, hour) in the places' time zone (`Africa/Tunis`). Levels become numbers: `EMPTY`=0, `LOW`=1, `MODERATE`=2, `BUSY`=3, `PACKED`=4.
2. **Average each slot, recent reports counting more.** A report's weight halves every 14 days (1.0 today, 0.5 two weeks ago, 0.25 four weeks ago). If a place got calmer recently, the forecast follows.
3. **Forecast = typical value of the matching slot.** "Next Tuesday 10h" is the weighted average of past Tuesdays at 10h, rounded to the nearest level.
4. **Best time to go** = the calmest predicted hour in the next 8 hours (the earliest one on a tie). Hours without a prediction are never picked.

### Confidence

| Confidence | Reports in the slot | Different days |
|------------|---------------------|----------------|
| `NONE`     | fewer than 3        | or fewer than 2 |
| `LOW`      | 3+                  | 2+ |
| `MEDIUM`   | 8+                  | 3+ |
| `HIGH`     | 20+                 | 5+ |

Ten reports from the same afternoon describe one afternoon, not a habit: that is why different days count. With `NONE`, the API returns `predictedLevel: null` instead of a made-up value. `historyConfidence` rates the history of the place as a whole (number of days with reports).

### Observed vs predicted

The forecast response keeps both apart:

- `observed`: the latest **real** report (user-submitted), with `minutesAgo`. Never a prediction.
- `forecast` and `bestTime`: **estimates** from history, labelled with `method` and a `disclaimer`.

```json
{
  "placeId": 5,
  "timezone": "Africa/Tunis",
  "method": "weekly-profile-v1",
  "disclaimer": "Predicted values are estimates based on past reports, not live measurements.",
  "observed": null,
  "forecast": [
    { "start": "2026-12-22T17:00:00+01:00", "predictedLevel": null, "score": null, "confidence": "NONE", "reportCount": 0 },
    { "start": "2026-12-22T18:00:00+01:00", "predictedLevel": "MODERATE", "score": 2.0, "confidence": "MEDIUM", "reportCount": 8 },
    { "start": "2026-12-22T19:00:00+01:00", "predictedLevel": "BUSY", "score": 2.8, "confidence": "MEDIUM", "reportCount": 18 }
  ],
  "bestTime": { "start": "2026-12-22T18:00:00+01:00", "predictedLevel": "MODERATE", "score": 2.0, "confidence": "MEDIUM" },
  "historyConfidence": "HIGH",
  "historyReportCount": 520,
  "message": null
}
```

Settings live in `application.properties` under `queuesense.prediction.*` (time zone, history weeks, half-life, horizon, minimum reports).

### Simulated data for development

A new database has no history, so nothing can be predicted (cold start). For development, the `simulator` profile generates 6 weeks of plausible reports: pharmacies busy in the morning and after work, the university restaurant packed at noon, banks and post offices busier at the start of the month, most places closed at night and on Sunday.

```bash
# In .env
SPRING_PROFILES_ACTIVE=simulator

docker compose up --build
```

Or without Docker: `mvn spring-boot:run -Dspring-boot.run.profiles=simulator`.

- If the database has no places, 7 demo places around Tunis are created first.
- Places that already have simulated data are skipped, so restarting does not duplicate it.
- Every generated row has `source = SIMULATED`. Simulated reports feed the prediction but are **never** shown as `observed` or `currentOccupancy`. To remove them: `DELETE FROM queue_reports WHERE source = 'SIMULATED';`
- The runner is disabled when the `prod` profile is active. Leave `SPRING_PROFILES_ACTIVE` empty in production.

### Known limits

- One time zone for all places.
- No holidays or special events (Ramadan opening hours, exam periods...).
- A slot with no reports could mean "closed" or "nobody reported": the API says "not enough data" in both cases.
- The forecast does not yet adjust to a live report (if it is packed right now, the next hour is probably busy too).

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
- [x] Frontend (React + Vite)
  - [x] Explore map with occupancy pins, search and type filters
  - [x] Place detail panel with forecast chart and best time
  - [x] Report Occupancy flow (real `POST`, live pin update)
  - [x] Business dashboard (KPIs, occupancy trend, insights)
  - [x] Home page with live map preview
  - [x] About and Pricing pages
- [x] Busy-hours statistics per place (weekly patterns endpoint)
- [x] Queue prediction: historical baseline with confidence
- [ ] Queue prediction: ML model (Python service)
- [x] CI with GitHub Actions
- [ ] Deployment
