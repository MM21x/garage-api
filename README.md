# Garage API

[![CI](https://github.com/MM21x/garage-api/actions/workflows/ci.yml/badge.svg)](https://github.com/MM21x/garage-api/actions/workflows/ci.yml)

A Java / Spring Boot REST API that tells car owners and used-car buyers which maintenance items are due or worth checking soon, and flags common mileage-related issues for that car's engine and gearbox.

## What it does

- **Maintenance due-item calculation**: Works out what is `OVERDUE`, `DUE_SOON`, or `OK` from both mileage and time since each part was last serviced (whichever comes first).
- **Limited-history handling**: When a vehicle has missing or partial service records, items are estimated against total mileage and model year and flagged as `UNKNOWN_HISTORY` when past their standard interval instead of being silently ignored.
- **Known issues with source & confidence**: Flags commonly reported issues near or inside the car's current mileage window (`CHECK_NOW`, `WATCH_SOON`, `CHECK_PAST_WINDOW`, or `RECENTLY_ADDRESSED` if a repair record exists), showing where each item came from (`source`) and how reliable it is (`confidence`: `HIGH`, `MEDIUM`, `LOW`).
- **Database-driven car catalogue with Flyway migrations**: Service schedules and known issues live in SQL tables (`service_interval` and `known_issue`), managed by versioned Flyway migrations (`src/main/resources/db/migration/`) and extendable at runtime via the catalogue API without changing code.
- **Input validation**: Validates 17-character ISO 3779 VINs (rejects wrong length, duplicates, and forbidden letters `I`, `O`, `Q`), rejects odometer updates or service records where mileage goes backwards, and returns structured JSON error responses.
- **Interactive API docs**: Built-in OpenAPI / Swagger UI at `/swagger-ui.html`.

## Tech stack

- Java 21
- Spring Boot 4 (WebMVC, Data JPA, Bean Validation)
- PostgreSQL (Docker Compose runtime) & H2 (local / test runtime)
- Flyway SQL schema & seed migrations (`ddl-auto=validate`)
- OpenAPI / Swagger UI (`springdoc-openapi`)
- Docker & Docker Compose
- JUnit 5, Spring MockMvc & GitHub Actions CI

## Running the project

### Option 1: Docker Compose with PostgreSQL (recommended)

```bash
docker compose up --build
```

This starts PostgreSQL 17, runs Flyway migrations automatically, and serves the API at `http://localhost:8080`.

### Option 2: Run locally with H2

Run the JUnit test suite:

```bash
./mvnw test
```

Start the API locally (H2 in-memory DB + Flyway migrations):

```bash
./mvnw spring-boot:run
```

Once running, open **Swagger UI** at `http://localhost:8080/swagger-ui.html` to explore and test every endpoint in the browser.

## API endpoints

### Vehicles
- `POST /api/vehicles` — register a vehicle (validates VIN format & uniqueness)
- `GET /api/vehicles` — list registered vehicles
- `GET /api/vehicles/{id}` — get a single vehicle
- `PATCH /api/vehicles/{id}/mileage` — update current odometer reading (rejects backwards mileage)

### Service history
- `POST /api/vehicles/{id}/service-records` — log a completed service (checks against current mileage and chronological order of existing records)
- `GET /api/vehicles/{id}/service-records` — list service history newest first

### Assessment
- `GET /api/vehicles/{id}/assessment` — returns prioritised `dueItems`, `flaggedIssues`, and a `limitedHistory` summary

### Model catalogue (database-driven)
- `GET /api/catalogue/intervals?profileKey=CSUA` — list service intervals (optionally filtered by engine/gearbox code)
- `POST /api/catalogue/intervals` — add a new service interval without changing code
- `GET /api/catalogue/issues?profileKey=CSUA` — list known issues
- `POST /api/catalogue/issues` — add a new known issue without changing code

Seeded profiles included in `src/main/resources/db/migration/V2__seed_catalogue.sql`:
- `CSUA` (Audi A4/A5 2.0 TDI) & `PNE` (6-speed manual gearbox)
- `CJXC` (VW Golf R / Audi S3 2.0 TFSI)
- `N47` (BMW 320d / 120d 2.0 diesel)

## Quick example

1. Register a vehicle:

```bash
curl -X POST http://localhost:8080/api/vehicles \
  -H "Content-Type: application/json" \
  -d '{
    "vin": "WAUZZZ8T0GA000001",
    "make": "Audi",
    "model": "A5",
    "modelYear": 2016,
    "engineCode": "CSUA",
    "gearboxCode": "PNE",
    "fuelType": "DIESEL",
    "transmissionType": "MANUAL",
    "currentMileageKm": 178500
  }'
```

2. Log a service record:

```bash
curl -X POST http://localhost:8080/api/vehicles/1/service-records \
  -H "Content-Type: application/json" \
  -d '{
    "componentCode": "OIL_CHANGE",
    "serviceDate": "2026-06-01",
    "mileageKm": 160000
  }'
```

3. Get the maintenance & known-issue assessment:

```bash
curl http://localhost:8080/api/vehicles/1/assessment
```

## Project structure

- `com.garage.vehicle` — `Vehicle` entity, VIN validation, vehicle service & REST controller
- `com.garage.history` — `ServiceRecord` entity, chronological mileage validation & REST controller
- `com.garage.catalogue` — `ServiceInterval` and `KnownIssue` entities, repositories & catalogue API
- `com.garage.assessment` — `AssessmentService` core due-item, limited-history, and known-issue evaluation logic
- `com.garage.common` — custom exceptions, `GlobalExceptionHandler`, and OpenAPI configuration
- `src/main/resources/db/migration/` — Flyway SQL schema and seed data migrations
