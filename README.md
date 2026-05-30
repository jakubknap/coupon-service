# Coupon Service

REST service for managing discount coupons with country-based restrictions, per-user limits, and concurrent-safe redemption.

---

## Table of Contents

- [Running the Application](#running-the-application)
- [Configuration](#configuration)
- [Overview](#overview)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [API Reference](#api-reference)
- [Error Codes](#error-codes)
- [Testing](#testing)
- [Key Design Decisions](#key-design-decisions)
- [Scalability Considerations](#scalability-considerations)

---

## Running the Application

### Prerequisites

- Docker and Docker Compose

### Step 1 - create `.env`

The repository contains only `.env.example`. Copy it before running anything:

```bash
cp .env.example .env
```

The default values work out of the box for local development. Edit the file if you need different credentials.

### Full stack with Docker Compose

```bash
docker compose up --build
```

Docker Compose automatically reads `.env` from the project root. This starts PostgreSQL, Redis, and the application. The service is available at `http://localhost:8080`.

> The `local` Spring profile is active in Compose, which maps private/loopback IPs to `PL` - useful for testing locally without a real public IP.

### Local development (IDE or Maven)

After copying `.env` (see above), start the infrastructure:

```bash
docker compose up postgres redis
```

Export the variables from `.env` into your shell (or configure your IDE to load them), then run the application with the `local` profile:

```bash
# Linux / macOS
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Windows PowerShell
Get-Content .env | Where-Object { $_ -notmatch '^#' -and $_ -ne '' } | ForEach-Object { $parts = $_ -split '=', 2; [System.Environment]::SetEnvironmentVariable($parts[0], $parts[1], 'Process') }
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
```

> IntelliJ IDEA: add the `.env` file in **Run Configuration → Environment variables → Load variables from file** (supported natively since 2023.1).

### Building the JAR

```bash
./mvnw package -DskipTests
java -jar target/coupon-service-1.0.0.jar
```

### Useful endpoints

| URL                                     | Description                   |
|-----------------------------------------|-------------------------------|
| `http://localhost:8080/swagger-ui.html` | Interactive API documentation |
| `http://localhost:8080/actuator/health` | Health check                  |

---

## Configuration

The project uses a `.env` file for environment-specific configuration. `.env.example` is tracked in git as a reference template; `.env` is gitignored.

| Variable                 | Default           | Description                                                         |
|--------------------------|-------------------|---------------------------------------------------------------------|
| `DB_NAME`                | `coupon_db`       | PostgreSQL database name                                            |
| `DB_USER`                | `coupon_user`     | PostgreSQL username                                                 |
| `DB_PASSWORD`            | `coupon_password` | PostgreSQL password                                                 |
| `SPRING_PROFILES_ACTIVE` | `local`           | Active Spring profile (`local` enables private-IP fallback to `PL`) |

**Docker Compose** reads `.env` automatically and injects the variables into all services.

**Local / IDE runs** require the variables to be exported to the shell or loaded via IDE tooling (see above). The `application.yaml` defaults match the values in `.env.example`, so
a plain `./mvnw spring-boot:run` against a locally running Postgres also works without any extra steps.

All properties can additionally be overridden at runtime via environment variables using Spring's relaxed binding convention (e.g., `SPRING_DATASOURCE_PASSWORD`).

The `private-ip-fallback-country` property is intentionally absent from the default `application.yaml`. It is only set in `application-local.yaml` (activated by the `local`
profile). In production, requests from private IPs fail with `E02001`, ensuring no silent misconfiguration sneaks through.

---

## Overview

The service exposes two REST endpoints:

| Operation       | Description                                                                              |
|-----------------|------------------------------------------------------------------------------------------|
| Create a coupon | Registers a new discount coupon with a unique code, usage limit, and country restriction |
| Redeem a coupon | Applies a coupon for a given user, enforcing country, uniqueness, and usage limit rules  |

**Business rules enforced:**

- Coupon codes are **case-insensitive** (`WIOSNA` and `wiosna` are the same) and stored normalized (UPPERCASE).
- A coupon can be used **at most `maxUsages` times** in total - first come, first served.
- A coupon is restricted to a single **country**, determined by the caller's IP address using the [ip-api.com](http://ip-api.com) geolocation service.
- Each user may redeem a given coupon **exactly once**.
- Attempting to use a nonexistent, exhausted, already-used, or country-restricted coupon returns a structured error response with a machine-readable error code.

---

## Tech Stack

| Layer             | Technology                                          |
|-------------------|-----------------------------------------------------|
| Language          | Java 21                                             |
| Framework         | Spring Boot 4                                       |
| Persistence       | PostgreSQL 18 + Spring Data JPA (Hibernate)         |
| Schema migrations | Flyway                                              |
| Cache             | Redis 8 (geo-location results)                      |
| HTTP client       | Spring RestClient                                   |
| Validation        | Jakarta Bean Validation (Hibernate Validator)       |
| API docs          | SpringDoc OpenAPI 3 / Swagger UI                    |
| Build             | Maven 3.9                                           |
| Containerization  | Docker + Docker Compose                             |
| Testing           | JUnit 5, Mockito, AssertJ, Testcontainers, WireMock |

---

## Architecture

The codebase follows a **layered architecture** with clear package boundaries and well-defined responsibilities.

```
com.example.coupon
├── config/              # Spring configuration (JPA auditing, RestClient, OpenAPI)
├── controller/          # REST layer - request handling, IP extraction, response mapping
│   └── api/             # CouponApi interface - OpenAPI annotations separated from controller
├── dto/                 # Request and response records
├── exception/           # Structured error handling
│   ├── domain/          # Business and geo-location exception types
│   ├── dto/             # FieldError, ErrorResponse
│   ├── handler/         # @RestControllerAdvice - business + global exception handlers
│   ├── mapper/          # Binding result → FieldError mapping
│   └── response/code/   # ResponseCode interface + enums (E0xxxx codes)
├── geolocation/         # Geo-location subsystem (Port/Adapter pattern)
│   └── ipapi/           # ip-api.com adapter
├── mapper/              # Entity <-> DTO mapping
├── model/               # JPA entities (BaseEntity, CouponEntity, CouponUsageEntity)
├── properties/          # Typed @ConfigurationProperties beans
├── repository/          # Spring Data JPA repositories
├── service/             # Business logic
├── util/                # IpUtil - IP extraction from HTTP headers
└── validation/          # Custom constraint annotations and validators
```

### Geo-location subsystem (Port/Adapter pattern)

```
GeoLocationPort (interface)
    └── CachingGeoLocationService   ← decorator: Redis-backed cache with fault tolerance
            └── GeoLocationProvider (interface)
                    └── IpApiGeoLocationClient  ← ip-api.com REST adapter
```

- **`GeoLocationPort`** is the dependency injected into the controller - the only contract the rest of the application sees.
- **`CachingGeoLocationService`** wraps any `GeoLocationProvider`. Redis failures are handled gracefully: a read failure falls through to the provider; a write failure is logged
  and swallowed, so a Redis outage never breaks coupon redemption.
- **`IpApiGeoLocationClient`** is the concrete HTTP adapter. Private/loopback IPs are intercepted before the external call and resolved via a configurable fallback country (useful
  in local and test environments).
- Swapping the geo-location provider (e.g., to MaxMind or another API) requires only implementing `GeoLocationProvider` and updating the Spring bean - no changes elsewhere.

### Error handling

All errors are returned in a uniform `ErrorResponse` structure:

```json
{
  "httpStatus": "404 NOT_FOUND",
  "errorCode": "E01000",
  "message": "Coupon not found",
  "timestamp": "2026-05-28T10:00:00.000Z",
  "traceId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "fieldErrors": null
}
```

- `traceId` is a per-request UUID that can be correlated with application logs.
- `fieldErrors` is populated only for validation failures (HTTP 400).
- Two `@RestControllerAdvice` handlers: `BusinessExceptionHandler` (highest precedence, handles domain exceptions) and `GlobalExceptionHandler` (catches framework and unexpected
  exceptions).

---

## API Reference

The full interactive API documentation is available at **`/swagger-ui.html`** when the application is running.

### POST `/api/v1/coupons` - Create coupon

**Request body:**

```json
{
  "code": "WIOSNA2026",
  "country": "PL",
  "maxUsages": 100
}
```

| Field       | Type   | Constraints                                               |
|-------------|--------|-----------------------------------------------------------|
| `code`      | String | 3–32 characters, alphanumeric + `-` `_`, case-insensitive |
| `country`   | String | Valid ISO 3166-1 alpha-2 country code                     |
| `maxUsages` | Long   | ≥ 1                                                       |

**Responses:**

| Status            | Condition                                                    |
|-------------------|--------------------------------------------------------------|
| `201 Created`     | Coupon created; `Location` header points to the new resource |
| `400 Bad Request` | Validation failure (field errors included)                   |
| `409 Conflict`    | Coupon code already exists                                   |

**Response body (201):**

```json
{
  "uuid": "4248a9bb-a1ba-4367-99f7-7a0045c6c19f",
  "code": "WIOSNA2026",
  "maxUsages": 100,
  "country": "PL",
  "createdAt": "2026-05-28T12:00:00.000Z"
}
```

---

### POST `/api/v1/coupons/use` - Redeem coupon

**Request body:**

```json
{
  "code": "WIOSNA2026",
  "userId": "user-abc-123"
}
```

| Field    | Type   | Constraints                              |
|----------|--------|------------------------------------------|
| `code`   | String | 3–32 characters, alphanumeric + `-` `_`  |
| `userId` | String | 1–255 characters, alphanumeric + `-` `_` |

The caller's country is resolved from the IP address of the HTTP request (`X-Forwarded-For` → `X-Real-IP` → `RemoteAddr`).

**Responses:**

| Status                      | Condition                                                  |
|-----------------------------|------------------------------------------------------------|
| `200 OK`                    | Coupon redeemed successfully                               |
| `400 Bad Request`           | Validation failure                                         |
| `403 Forbidden`             | Coupon not available in the caller's country               |
| `404 Not Found`             | Coupon code does not exist                                 |
| `422 Unprocessable Content` | Coupon already used by this user, or usage limit exhausted |
| `503 Service Unavailable`   | Geo-location service is unavailable                        |

**Response body (200):**

```json
{
  "code": "WIOSNA2026",
  "userId": "user-abc-123",
  "message": "Coupon applied successfully"
}
```

---

## Error Codes

### Global (`E00xxx`)

| Code     | HTTP | Description                      |
|----------|------|----------------------------------|
| `E00000` | 400  | Bad Request / validation failure |
| `E00001` | 403  | Forbidden                        |
| `E00002` | 404  | Not Found                        |
| `E00003` | 500  | Unexpected internal error        |

### Coupon (`E01xxx`)

| Code     | HTTP | Description                            |
|----------|------|----------------------------------------|
| `E01000` | 404  | Coupon not found                       |
| `E01001` | 422  | Coupon already used by this user       |
| `E01002` | 422  | Coupon exhausted (max usage reached)   |
| `E01003` | 409  | Coupon code already exists             |
| `E01004` | 403  | Coupon not available in user's country |

### Geo-location (`E02xxx`)

| Code     | HTTP | Description                                                               |
|----------|------|---------------------------------------------------------------------------|
| `E02000` | 503  | Geo-location service unavailable                                          |
| `E02001` | 422  | Cannot resolve country for a private/loopback IP (no fallback configured) |

---

## Testing

Run the full test suite:

```bash
./mvnw test
```

### Test layers

| Test class                        | Type                         | What it covers                                                                                                                                                                  |
|-----------------------------------|------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `CreateCouponServiceTest`         | Unit (Mockito)               | Coupon creation flow, duplicate handling, normalization                                                                                                                         |
| `UseCouponServiceTest`            | Unit (Mockito)               | Redemption flow, concurrency protection, business rule priorities                                                                                                               |
| `CachingGeoLocationServiceTest`   | Unit (Mockito)               | Cache hit/miss, Redis read failure fallback, Redis write failure tolerance                                                                                                      |
| `IpApiGeoLocationClientTest`      | Integration (WireMock)       | Success response, fail status, empty body, missing country code, timeout, malformed JSON, server error                                                                          |
| `IpUtilTest`                      | Unit                         | `X-Forwarded-For` parsing (multi-IP, trimming, `unknown`), `X-Real-IP` fallback, `RemoteAddr` fallback, private IP classification (loopback, RFC-1918 ranges, link-local, IPv6) |
| `CouponControllerIntegrationTest` | Integration (Testcontainers) | Full HTTP stack against real PostgreSQL and Redis containers                                                                                                                    |

### Integration test highlights

Testcontainers spins up actual **PostgreSQL and Redis containers** - no H2, no in-memory substitutes. Flyway migrations run exactly as they do in production.

**Concurrency test** (`useCoupon_concurrentRequests_respectMaxUses`):

```
maxUsages = 5, threads = 20
→ exactly 5 threads succeed (HTTP 200)
→ exactly 15 threads receive E01002 (HTTP 422)
→ no over-redemption, no unexpected errors
```

Twenty threads are held at a `CountDownLatch` start gate and released simultaneously. The test verifies that the atomic `incrementUsageIfAvailable` query and the database unique
constraint together prevent any over-redemption under true concurrent load.

---

## Key Design Decisions

### 1. Atomic usage increment via conditional UPDATE

The core of concurrent-safe redemption is a single JPQL `UPDATE` that increments the counter only when `currentUsages < maxUsages`:

```java

@Modifying
@Query("""
        UPDATE CouponEntity c
        SET c.currentUsages = c.currentUsages + 1
        WHERE c.code = :code
          AND c.currentUsages < c.maxUsages
        """)
int incrementUsageIfAvailable(String code);
```

Returning `0` means the coupon is exhausted. This eliminates the read-modify-write race condition that a naive `findById` + `setCurrentUsages` + `save` pattern would introduce
under concurrent requests.

### 2. Database as the final consistency guarantee

Database-level constraints act as the ultimate safety net, independent of application logic:

- `UNIQUE (coupon_id, user_id)` on `coupon_usages` - prevents one user from redeeming the same coupon twice even under race conditions.
- `CHECK (current_usages <= max_usages)` on `coupons` - prevents over-incrementing if the application logic is bypassed.
- `UNIQUE (code)` on `coupons` - prevents duplicate coupon creation under concurrent POST requests.

`DataIntegrityViolationException` is caught explicitly in the service layer and translated to the appropriate business error code.

### 3. Pre-check + constraint safety net for coupon creation

```java
// Fast-fail for the common case - clean business flow, good log message
if (couponRepository.existsByCode(normalizedCode)) {
        throw new CouponException(E01003);
}

try {
    couponRepository.saveAndFlush(coupon);
} catch (DataIntegrityViolationException ex) {
    // Concurrent duplicate - the DB constraint caught what the pre-check missed
    throw new CouponException(E01003);
}
```

The `existsByCode` check is a performance and readability optimization. The `DataIntegrityViolationException` catch is the correctness guarantee.

### 4. Redis cache with fault tolerance

If Redis is unavailable, geo-location resolution continues via the HTTP provider. The cache is best-effort:

```java
private String readFromCache(String ip) {
    try {
        return redisTemplate.opsForValue()
                            .get(CACHE_KEY_PREFIX + ip);
    } catch (Exception ex) {
        log.warn("Redis read failed: ...");
        return null;   // fall through to the provider
    }
}
```

A Redis outage degrades performance (more external HTTP calls) but does not make the service unavailable.

### 5. IP extraction for proxy and load-balancer environments

Client IP is resolved in priority order:

1. `X-Forwarded-For` header - first IP in the chain (leftmost = original client)
2. `X-Real-IP` header
3. `HttpServletRequest.getRemoteAddr()`

Blank, null, and `unknown` values are treated as absent. The implementation handles multi-value `X-Forwarded-For` headers by splitting on `,` and trimming whitespace.

### 6. Case-insensitive coupon codes

Codes are normalized to UPPERCASE immediately on input (both creation and redemption). The database `CHECK (code = upper(code))` constraint enforces this at the storage level - it
is impossible to store mixed-case codes even through direct DB access.

### 7. OpenAPI contract separated from implementation

`CouponApi` is a pure interface that carries all Swagger/OpenAPI annotations. `CouponController` implements it and contains only routing and wiring. This keeps the controller
readable and makes it trivial to see which annotations come from the framework vs. the documentation contract.

### 8. Structured, typed error codes

`ResponseCode` is an interface implemented by three enums:

```
ResponseCode (interface)
├── GlobalResponseCode     E00xxx - framework and generic errors
├── CouponResponseCode     E01xxx - coupon business errors
└── GeoLocationResponseCode E02xxx - geo-location errors
```

This structure makes it easy to add new error domains without modifying existing enums, keeps HTTP status and human-readable message co-located with the code, and allows test
assertions against enum constants instead of magic strings.

---

## Scalability Considerations

The service is designed to run as multiple stateless instances behind a load balancer.

- **No in-process state** - all shared state lives in PostgreSQL and Redis.
- **Atomic increment query** - the `currentUsages` counter is updated in a single SQL `UPDATE` without application-level locking, so multiple instances contend only at the database
  row level.
- **Database constraints as the last line of defense** - even if two instances pass their pre-checks simultaneously, the unique constraint and CHECK constraint prevent inconsistent
  data.
- **Shared Redis geo-location cache** - a warm cache across all instances means the external ip-api.com rate limit is not a bottleneck under high traffic.
- **Stateless JWT-ready design** - the `userId` field in the redemption request is an opaque external identifier; integrating authentication (e.g., extracting `userId` from a JWT)
  requires no model changes.
- **Flyway advisory lock** - when multiple instances start simultaneously, Flyway's PostgreSQL advisory locking ensures schema migrations run exactly once.

---

*PS: Yes, this README had AI assistance. The code itself is my own work - designed, implemented, and reasoned through by me. AI was occasionally consulted on minor questions*
