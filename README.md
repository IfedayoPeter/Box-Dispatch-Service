# Box Dispatch Service

A REST service for managing boxes that carry and deliver small items to remote
locations. Built with Java and Spring Boot, backed by an in-memory H2 database
that is preloaded with sample data on startup.

---

## Requirements

- **JDK 21 or newer** (developed and verified on JDK 25)
- No Maven installation needed: the project ships with the Maven Wrapper
- No database to install: H2 runs in memory

---

## Build

```bash
./mvnw clean package
```

On Windows `cmd` / PowerShell:

```bash
mvnw.cmd clean package
```

## Run

```bash
./mvnw spring-boot:run
```

Or run the packaged jar:

```bash
java -jar target/box-service-1.0.0.jar
```

The service starts on **http://localhost:8080**.

## Test

```bash
./mvnw test
```

25 tests cover the business rules (weight limit, battery threshold, state
transitions, batch atomicity, concurrent loading) and the REST layer (status
codes, validation, JSON error shapes).

---

## Interactive API docs (Swagger UI)

**Swagger UI opens in your default browser automatically when the app starts.**
The console also prints every entry point:

```
------------------------------------------------------------
  Box Dispatch Service is running

  API          http://localhost:8080/api/boxes
  Swagger UI   http://localhost:8080/swagger-ui.html
  API docs     http://localhost:8080/v3/api-docs
  H2 console   http://localhost:8080/h2-console
------------------------------------------------------------
```

To start without opening a browser (CI, headless servers, or just preference):

```bash
java -jar target/box-service-1.0.0.jar --app.open-browser=false
```

The launch is skipped automatically on headless machines, and a failure to open
one is logged at debug level; it can never prevent the service from starting.

If you would rather navigate yourself:

**http://localhost:8080/swagger-ui.html**

Every endpoint can be called from the browser via "Try it out", which also
avoids the shell quoting differences described under
[Calling the API from PowerShell](#calling-the-api-from-powershell).

The raw OpenAPI 3 document is at **http://localhost:8080/v3/api-docs**.

> **Note on the springdoc version.** `springdoc-openapi` is pinned to **2.7.0**
> in `pom.xml`. Versions 2.8.x and 2.9.x target Spring Boot 3.5 and fail to
> start on Boot 3.4.1: their `AbstractSwaggerConfigurer` appends to a resource
> pattern that already ends in `/**`, which `PathPatternParser` rejects
> (`No more pattern data allowed after {*...}`). Bump the two together.

---

## API

Base path: `/api/boxes`

| # | Action | Method | Path |
|---|--------|--------|------|
| 1 | Create a box | `POST` | `/api/boxes` |
| 2 | Load a box with items | `POST` | `/api/boxes/{txref}/items` |
| 3 | Check loaded items | `GET` | `/api/boxes/{txref}/items` |
| 4 | Check boxes available for loading | `GET` | `/api/boxes/available` |
| 5 | Check battery level | `GET` | `/api/boxes/{txref}/battery` |
| 6 | Get a single box (supports the `Location` header) | `GET` | `/api/boxes/{txref}` |

### 1. Create a box

```bash
curl -X POST http://localhost:8080/api/boxes \
  -H 'Content-Type: application/json' \
  -d '{"txref":"DEMO-0001","weightLimit":500,"batteryCapacity":85}'
```

```json
{"txref":"DEMO-0001","weightLimit":500,"loadedWeight":0,"remainingCapacity":500,"batteryCapacity":85,"state":"IDLE"}
```

`state` is optional and defaults to `IDLE`.

### 2. Load a box with items

```bash
curl -X POST http://localhost:8080/api/boxes/DEMO-0001/items \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"name":"Medicine_A","weight":150,"code":"MED_A_01"},{"name":"Test-Kit_2","weight":100,"code":"KIT_2"}]}'
```

```json
{"txref":"DEMO-0001","weightLimit":500,"loadedWeight":250,"remainingCapacity":250,"batteryCapacity":85,"state":"LOADING"}
```

### 3. Check loaded items

```bash
curl http://localhost:8080/api/boxes/DEMO-0001/items
```

```json
[{"name":"Medicine_A","weight":150,"code":"MED_A_01"},{"name":"Test-Kit_2","weight":100,"code":"KIT_2"}]
```

### 4. Check available boxes

```bash
curl http://localhost:8080/api/boxes/available
```

Returns boxes that are in a loadable state, at or above 25% battery, and still
have spare capacity.

### 5. Check battery level

```bash
curl http://localhost:8080/api/boxes/DEMO-0001/battery
```

```json
{"txref":"DEMO-0001","batteryCapacity":85}
```

### Calling the API from PowerShell

In **Windows PowerShell 5.1**, `curl` is an alias for `Invoke-WebRequest`, which
does not accept curl's `-H` / `-d` flags, so the bash examples above fail with a
parameter-binding error. (PowerShell 7 aliases `curl` to the real `curl.exe`,
where they work unchanged.)

The most reliable option in either version is the native cmdlet:

```powershell
$body = '{"items":[{"name":"Medicine_A","weight":150,"code":"MED_A_01"}]}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/boxes/BOX-0001/items" -ContentType "application/json" -Body $body
```

`Invoke-RestMethod` throws on 4xx, so wrap rejection cases to see the JSON body:

```powershell
$body = '{"items":[{"name":"Small","weight":10,"code":"SML_1"}]}'
try { Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/boxes/BOX-0005/items" -ContentType "application/json" -Body $body } catch { $_.ErrorDetails.Message }
```

To use curl instead, call `curl.exe` explicitly and pass the JSON in **single
quotes**: backslash-escaped double quotes are mangled before curl sees them:

```powershell
curl.exe -s -X POST http://localhost:8080/api/boxes/BOX-0001/items -H "Content-Type: application/json" -d '{"items":[{"name":"Medicine_A","weight":150,"code":"MED_A_01"}]}'
```

Simplest of all: use **Swagger UI** at http://localhost:8080/swagger-ui.html and
avoid shell quoting altogether.

---

## Business rules

Both required rules are enforced in the service layer, so they hold regardless
of which entry point invokes them.

**A box cannot be loaded beyond its weight limit.**

`BOX-0003` is preloaded with 120g of its 300g limit, leaving 180g:

```bash
curl -X POST http://localhost:8080/api/boxes/BOX-0003/items \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"name":"TooHeavy","weight":200,"code":"HVY_1"}]}'
```

```json
{"status":409,"error":"Conflict","message":"Loading 200g would exceed the capacity of box 'BOX-0003': limit 300g, already loaded 120g, remaining 180g"}
```

A box that is sealed or in flight is rejected on state before weight is even
considered: `BOX-0004` is `LOADED`:

```json
{"status":409,"error":"Conflict","message":"Box 'BOX-0004' is in state LOADED and cannot accept items"}
```

**A box below 25% battery cannot enter LOADING.** `BOX-0005` is preloaded at 15%:

```bash
curl -X POST http://localhost:8080/api/boxes/BOX-0005/items \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"name":"Small","weight":10,"code":"SML_1"}]}'
```

```json
{"status":409,"error":"Conflict","message":"Box 'BOX-0005' has battery 15%, which is below the 25% required for loading"}
```

---

## Error handling

Every response is JSON, including failures; there is no HTML error page.

| Status | Meaning |
|--------|---------|
| `400 Bad Request` | Validation failure or malformed JSON; includes a per-field breakdown |
| `404 Not Found` | No box with the given `txref` |
| `409 Conflict` | Duplicate `txref`, or a load rejected by a business rule |

A validation failure names each offending field:

```json
{
  "timestamp": "2026-08-20T07:38:42Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "fieldErrors": [
    {"field": "items[0].name", "message": "name may contain only letters, numbers, hyphen and underscore"},
    {"field": "items[0].code", "message": "code may contain only upper case letters, numbers and underscore"}
  ]
}
```

---

## Preloaded data

Seeded from `src/main/resources/data.sql` on every startup, chosen to make each
rule and edge case testable immediately.

| txref | Weight limit | Battery | State | Note |
|-------|-------------|---------|-------|------|
| BOX-0001 | 500g | 100% | IDLE | Empty, fully available |
| BOX-0002 | 400g | 75% | IDLE | Empty |
| BOX-0003 | 300g | 50% | LOADING | Partially loaded: 120g of 300g |
| BOX-0004 | 200g | 90% | LOADED | **Full**: no capacity left |
| BOX-0005 | 500g | 15% | IDLE | **Below the 25% battery threshold** |
| BOX-0006 | 250g | 25% | IDLE | **Exactly at the threshold**: loading allowed |
| BOX-0007 | 500g | 60% | DELIVERING | In flight |
| BOX-0008 | 350g | 80% | DELIVERED | |
| BOX-0009 | 450g | 40% | RETURNING | |
| BOX-0010 | 500g | 20% | IDLE | Below the battery threshold |

`GET /api/boxes/available` returns BOX-0001, BOX-0002, BOX-0003 and BOX-0006,
excluding the full box, both low-battery boxes, and the three in-flight ones.

### H2 console

Available at http://localhost:8080/h2-console while the app runs
(JDBC URL `jdbc:h2:mem:boxdb`, user `sa`, no password).

---

## Assumptions

The task invited assumptions for anything the specification left open. These are
the decisions taken, and why.

**Weight is an integer number of grams.** The limit is given as "500gr", and
grams are a fine enough unit for items of this size. Integers avoid the rounding
errors that floating-point weights would introduce when summing a load against a
limit.

**`txref` is supplied by the client and is the public identifier.** Boxes are
physical hardware whose reference is assigned at manufacture, so the service
records it rather than generating one. It is unique, and the API addresses boxes
by it; the numeric primary key is never exposed.

**Items are per-load records, not a shared catalogue.** Each row is one physical
unit sitting in one box. Two boxes carrying the same product hold two separate
rows, so `code` is deliberately not unique across the table.

**Loading is permitted in `IDLE` and `LOADING` only.** These are the two states
where a box is on the ground and accepting cargo. A box that is `LOADED`,
`DELIVERING`, `DELIVERED` or `RETURNING` is rejected with a 409: items cannot
be added to a box that is sealed or in flight.

**A box moves to `LOADING` on its first item, and to `LOADED` when full.** The
specification defines both states but not the transition between them. Reaching
exactly zero remaining capacity is the one unambiguous point at which a box can
be called fully loaded. A partially filled box stays `LOADING` and can be topped
up. Dispatch transitions beyond that (`DELIVERING` onward) belong to the box
communication layer, which the task places out of scope.

**A load request is all-or-nothing.** If any item in a batch would breach the
weight limit, the entire request is rejected and nothing is stored. A caller
never has to work out which half of their payload was applied.

**The battery check is a floor, not a range.** Loading is blocked *below* 25%,
so exactly 25% is allowed, matching the wording "below 25%". `BOX-0006` is
preloaded at exactly 25% to make this boundary testable.

**Battery is reported, not simulated.** The service stores the last known level
and returns it. Real readings would come from the box itself, which is outside
the scope of this task. There is no periodic battery-audit task, as the
specification does not ask for one.

**Concurrent loads on one box are serialised with a row lock.** Two simultaneous
requests could otherwise each read the same remaining capacity, both pass the
check, and jointly overshoot the limit. `loadItems` therefore selects the box
`FOR UPDATE`, holding the row until the transaction commits, so the capacity
check and the insert that follows it are atomic.

A `@Version` column alone was not sufficient here, which is worth recording
because it is the intuitive choice: adding to the inverse side of the
`items` association does not dirty the box row, and a box already in `LOADING`
has its state rewritten to the same value, so Hibernate's dirty check finds no
change and never increments the version. `ConcurrentLoadTest` reproduces this:
it puts 320g into a 300g box against the optimistic-locking version, and passes
once the pessimistic lock is in place.

**Storage is in-memory H2.** The task requires the project to be buildable and
runnable with preloaded data, and H2 achieves that with nothing to install.
Data resets on restart. Swapping in a persistent database is a matter of
changing the datasource properties; no application code depends on H2.

**Authentication is out of scope.** The task describes no actors or roles, so
the API is open. A production deployment would sit behind authentication.

---

## Project layout

```
src/main/java/com/example/boxservice/
├── domain/       Box, Item, BoxState, BoxLimits (shared constants)
├── repository/   Spring Data JPA repository
├── service/      BoxService, all business rules, and its exceptions
└── web/          BoxController, GlobalExceptionHandler, DTOs
```

DTOs are kept separate from entities so validation constraints live on the
request objects and JPA types never leak into the API contract.
