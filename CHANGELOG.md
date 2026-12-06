# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versioning: [SemVer](https://semver.org/).

## [Unreleased]

## [0.2.0] - 2026-12-06

### Fixed
- Two overlapping booking requests racing each other could deadlock in Postgres, and the loser got a
  500. The deadlock is the slot conflict surfacing another way, so it now returns the same 409
  `HideSlotUnavailable` as the other ways of losing the race. The race test, which this made flaky,
  now names any unexpected outcome.

### Changed
- The app's own JSON is on Jackson 3: the contexts inject Boot 4's `JsonMapper`, and the
  `spring-boot-jackson2` bridge and `jackson-datatype-jsr310` are gone. Outbox and event payloads keep
  their format, and a test reads one written by the Jackson 2 mapper. The species context keeps
  Jackson 2 for its Elasticsearch client.
- Module boundaries are verified with Spring Modulith (`ModularityTest`): no cycles, and nothing
  reaches into another module's adapters or application services. The two intended dependencies
  (the shared kernel; the orchestrators' use of a context's ports, events and domain types) are
  declared in the test, and a second test proves the declarations still catch a real leak.
- Each error-to-HTTP mapping covers every error type with no `else` branch, so a new error type
  fails to compile until it gets a status.
- The UI uses `@raby/ripple` 0.3's `scope` and `resource`.
- Gradle 9.9.3, Kotlin 2.4.21, vite 8 and jsdom 31; Arrow, jOOQ, coroutines and the test libraries
  on newer minor versions; a clean `npm audit` for the UI.
- CI: every commit on `main` gets a complete run (a newer merge no longer cancels the older run),
  on the current major versions of the GitHub Actions. Dependabot skips TypeScript 7 until
  typescript-eslint supports it.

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
