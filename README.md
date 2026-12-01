# bird-platform

[![CI](https://github.com/raby/bird-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/raby/bird-platform/actions/workflows/ci.yml)

A birding platform built as a reference for backend design in Kotlin and Spring Boot: eleven bounded
contexts, each a hexagon, each built around one pattern the domain actually calls for. Booking a bird
hide is a concurrency problem; owning a survey plot for a season is an event-sourced history; syncing
to eBird needs an anti-corruption layer. Written up as a case study at
[digitalbluebird.com/work/bird-platform](https://digitalbluebird.com/work/bird-platform), with a
[live demo](https://digitalbluebird.com/bird-platform/) of the UI.

## The contexts

| Context | What it shows |
|---|---|
| `identity` | A user aggregate behind a JDBC repository, tested against real Postgres (Testcontainers). |
| `observations` | The sighting aggregate, and a transactional outbox: events written in the same transaction as the change. |
| `species` | An Elasticsearch read model behind a port, searched by the UI; an in-JVM read model stands in for it in the demo. |
| `bookings` | Hide-slot bookings: optimistic locking, a state machine and idempotency keys. Overlapping active bookings are impossible at the storage layer (a Postgres `EXCLUDE` constraint), and an outbox-driven projection serves hide availability. |
| `permits` | A saga: caps daily visitors during a rarity, and compensates by cancelling the over-cap booking. |
| `expeditions` | A process manager: several hides booked as one all-or-nothing outing. |
| `surveys` | Event-sourced plot ownership: a plot's state is the fold of an append-only stream. |
| `notifications` | An idempotent inbox consumer: booking events de-duplicated, dispatched at least once. |
| `reserves` | A geospatial catalogue: reserves near a point, with PostGIS. |
| `integrations:ebird` | An anti-corruption layer over eBird, behind a circuit breaker. |
| `integrations:taxonomy` | A read-through cache that serves stale data when the external authority is down. |

[`docs/domain_context.md`](docs/domain_context.md) explains the domain and why each context needs
what it has; [`docs/bounded_contexts.md`](docs/bounded_contexts.md) has the context map and module
layout.

## Architecture

Each context is a Gradle module with the same hexagonal layout: `domain` (with its inbound and
outbound ports), `application`, `adapter` and `config`.
[ArchUnit](api/src/test/kotlin/com/digitalbluebird/ArchitectureTest.kt) keeps the domain free of
Spring, Jakarta, JDBC and adapters. Errors are values (Arrow's `Either`), persistence is plain SQL
(`NamedParameterJdbcTemplate`) with Flyway migrations per context, and `api` assembles the contexts
into one Spring Boot application, structured as a Spring Modulith (`@Modulithic`).

The UI in [`ui/`](ui/) has no framework: it is built on [`@raby/ripple`](https://github.com/raby/ripple),
a fine-grained reactivity library, and ships in about 7 kB gzipped.

## Run the demo

The whole platform on Postgres alone, with the UI served from the same origin:

```bash
docker compose -f docker-compose.demo.yml up --build
```

Then open <http://localhost:8080>. Postgres has no volume, so every run starts clean.

## Develop

Java 21 (Gradle provisions it if missing) and Docker. `docker-compose.yml` starts the full set of
dependencies (Postgres with PostGIS, Elasticsearch and Redis) for running the API from an IDE:

```bash
docker compose up -d
./gradlew build          # compile and test every module
```

Integration tests use Testcontainers and skip cleanly when Docker isn't running.

The UI:

```bash
cd ui
npm ci
npm run dev              # against an in-memory mock of the API
npm test                 # Vitest
```

Set `VITE_API_BASE` to point the UI at a running API instead of the mock.

## Licence

[MIT](LICENSE)
