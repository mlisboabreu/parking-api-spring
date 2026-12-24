# Parking API (Spring Boot)

REST API in **Java 21 and Spring Boot** to manage vehicles and parking sessions. It uses **JPA/Hibernate with MySQL**, **JWT authentication** (Spring Security) and automated tests with **JUnit 5, Mockito and MockMvc**.

> Portfolio project. The domain (parking entry/exit and fee calculation) is a simplified version of what a parking or toll-payment backend does.

## Stack

- Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Security, OAuth2 Resource Server)
- Hibernate + MySQL 8 (H2 in MySQL mode for tests)
- JWT (HS256) signed with a secret from an environment variable
- JUnit 5, Mockito, MockMvc, Spring Security Test (22 tests)
- OpenAPI/Swagger UI (springdoc), Maven wrapper
- Docker + docker-compose, GitHub Actions

## What it demonstrates

- Layered architecture: controller -> service -> repository -> entity, with DTOs (Java records)
- REST design and HTTP status codes (201, 400, 401, 404, 409)
- JPA entities and relationships (`User` 1-N `Vehicle` 1-N `ParkingSession`), JPQL queries with `JOIN` and aggregation (`SUM`)
- Authentication and authorization: register, login, stateless JWT, each user only sees their own data
- Business rule isolated in a testable class (`FeeCalculator`): first 15 minutes free, then each started hour is charged
- Global error handling with `@RestControllerAdvice` and Bean Validation
- Unit tests (rule and service with mocks and a fixed `Clock`) and integration tests (full HTTP flow with an in-memory database)

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/register` | no | Create a user |
| POST | `/auth/login` | no | Returns a JWT |
| POST | `/vehicles` | yes | Register a vehicle (plate, model) |
| GET | `/vehicles` | yes | List my vehicles |
| POST | `/vehicles/{id}/entry` | yes | Start a parking session |
| POST | `/sessions/{id}/exit` | yes | End the session and calculate the fee |
| GET | `/sessions` | yes | List my sessions |
| GET | `/sessions/revenue?from=&to=` | yes | Sum of fees of closed sessions in a period (ISO date-time) |

Swagger UI: http://localhost:8080/swagger-ui/index.html

## Run with Docker (MySQL)

```bash
cp .env.example .env     # then change the values
docker compose up --build
```

## Run the tests

```bash
./mvnw verify            # Windows: mvnw.cmd verify
```

Tests use H2, so no database is needed.

## Quick example

```bash
curl -X POST localhost:8080/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","password":"s3cretpass"}'

TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","password":"s3cretpass"}' | jq -r .accessToken)

curl -X POST localhost:8080/vehicles -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"plate":"ABC1D23","model":"Fiat Uno"}'
curl -X POST localhost:8080/vehicles/1/entry -H "Authorization: Bearer $TOKEN"
curl -X POST localhost:8080/sessions/1/exit  -H "Authorization: Bearer $TOKEN"
```

## Pricing rule

| Stay | Fee (R$ 8.00 / hour) |
|---|---|
| up to 15 min | 0.00 |
| 16 to 60 min | 8.00 |
| 61 to 120 min | 16.00 |

Rate and free period are configurable in `application.properties`.
