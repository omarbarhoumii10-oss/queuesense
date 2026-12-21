# QueueSense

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

## Getting started

Requirements: JDK 17 and Maven.

```bash
mvn test
```

Running the app needs a PostgreSQL database (Docker setup coming in a later step). Connection settings are read from `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

## Roadmap

Each step is developed on its own branch and merged through a pull request.

- [x] Project setup: Maven, Spring Boot skeleton, README
- [ ] Domain model: `Place` and `QueueReport` JPA entities
- [ ] REST API: CRUD for places, submit and read queue reports
- [ ] Validation and error handling
- [ ] Unit and integration tests
- [ ] Docker and Docker Compose (API + PostgreSQL)
- [ ] Database migrations (Flyway)
- [ ] Real-time updates (WebSocket or SSE)
- [ ] Frontend: React + Leaflet map
- [ ] Busy-hours statistics per place
- [ ] Queue prediction model
- [ ] CI with GitHub Actions
- [ ] Deployment
