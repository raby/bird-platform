# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versioning: [SemVer](https://semver.org/).

## [Unreleased]

## [0.1.0] - 2026-12-01

The first release. Built on Spring Boot 4.2, Spring Modulith 2.2, Kotlin 2.4 and Java 21, with
Postgres (PostGIS) and Elasticsearch 9.

### Added
- Eleven bounded contexts, each a Gradle module with the same hexagonal layout:
  - `identity`: a user aggregate behind a JDBC repository.
  - `observations`: the sighting aggregate, with a transactional outbox.
  - `species`: an Elasticsearch read model behind a port.
  - `bookings`: hide-slot bookings with optimistic locking, a state machine and idempotency keys;
    overlapping active bookings ruled out by a Postgres `EXCLUDE` constraint; an outbox-driven
    hide-availability projection.
  - `permits`: a saga that caps daily visitors and compensates by cancelling the over-cap booking.
  - `expeditions`: a process manager booking several hides as one all-or-nothing outing.
  - `surveys`: event-sourced plot ownership.
  - `notifications`: an idempotent inbox consumer.
  - `reserves`: a geospatial catalogue on PostGIS.
  - `integrations:ebird`: an anti-corruption layer behind a circuit breaker.
  - `integrations:taxonomy`: a read-through cache that serves stale data when the authority is down.
- A framework-free UI on [`@raby/ripple`](https://github.com/raby/ripple): species search, the booking
  flow, and a two-panel demo of the optimistic lock.
- A one-container demo of the whole platform on Postgres alone (`docker-compose.demo.yml`).
- CI: the Gradle build with every test, including the Testcontainers integration tests; the UI's
  lint, type check, tests and build; and a smoke test of the running demo. Dependabot.
- A README and an MIT licence.
