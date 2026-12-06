package com.digitalbluebird

import assertk.assertThat
import assertk.assertions.containsAtLeast
import assertk.assertions.isEmpty
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import org.springframework.modulith.core.ApplicationModules

// The app is @Modulithic: each top-level package under com.digitalbluebird is an application module,
// and only a module's base package is its public API. verify() would flag any use of another module's
// sub-packages; this test declares the two kinds of dependency the architecture intends and fails on
// everything else (a module reaching into another's adapters or application services, or a cycle).
//
// The declarations live here rather than as Modulith annotations on the packages themselves, because
// the packages to expose are domain packages (ports and events), and ArchitectureTest keeps Spring out
// of those. ArchitectureTest checks the layering inside each module; this checks the lines between them.
class ModularityTest {

    private val modules = ApplicationModules.of(BirdPlatformApplication::class.java)

    @Test
    fun `module boundaries hold, apart from the declared dependencies`() {
        val undeclared = modules.detectViolations().messages.filterNot { isDeclared(it) }
        assertThat(undeclared, "undeclared dependencies between modules").isEmpty()
    }

    @Test
    fun `the declarations admit only what they name`() {
        // The shared kernel, and an orchestrator using a context's port, event or model: allowed.
        assertThat(isDeclared(violation("bookings", "com.digitalbluebird.shared.domain.InstantRange", "shared"))).isTrue()
        assertThat(isDeclared(violation("saga", "com.digitalbluebird.bookings.domain.port.inbound.ConfirmBooking", "bookings"))).isTrue()
        // A context reaching into another context, or anyone reaching into adapters or services: not.
        assertThat(isDeclared(violation("bookings", "com.digitalbluebird.observations.domain.event.SightingRecorded", "observations"))).isFalse()
        assertThat(isDeclared(violation("saga", "com.digitalbluebird.bookings.adapter.outbound.persistence.JdbcBookingRepository", "bookings"))).isFalse()
        assertThat(isDeclared(violation("saga", "com.digitalbluebird.bookings.application.BookingService", "bookings"))).isFalse()
    }

    @Test
    fun `the modules are the ones the architecture names`() {
        assertThat(modules.map { it.identifier.toString() }).containsAtLeast(
            "shared", "identity", "observations", "species", "reserves", "bookings", "expeditions",
            "surveys", "permits", "notifications", "integrations", "saga", "expedition", "notify", "integration",
        )
    }

    private companion object {
        /** The modules in `api` that coordinate the bounded contexts (sagas, process managers, relays). */
        val ORCHESTRATORS = setOf("saga", "expedition", "notify", "integration")

        /** What an orchestrator may use in a context: its use cases and SPIs, its events, its model. */
        val CONTEXT_API = Regex("""\.domain(\.port\.(inbound|outbound)|\.event)?\.[A-Z][\w$]*$""")

        val VIOLATION = Regex("""Module '([^']+)' depends on non-exposed type ([\w.$]+) within module '([^']+)'!""")

        fun violation(from: String, type: String, to: String) =
            "Module '$from' depends on non-exposed type $type within module '$to'!"

        fun isDeclared(message: String): Boolean {
            val (from, type, to) = VIOLATION.find(message)?.destructured ?: return false
            return when {
                to == "shared" -> true // the shared kernel: value types, the outbox, resilience
                from in ORCHESTRATORS -> CONTEXT_API.containsMatchIn(type)
                else -> false
            }
        }
    }
}
