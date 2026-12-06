package com.digitalbluebird

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.digitalbluebird.bookings.domain.event.BookingConfirmedEvent
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

// BP8 moved the app's ObjectMapper from Jackson 2 (through Boot's spring-boot-jackson2 bridge) to
// Jackson 3 (Boot's own JsonMapper). The mapper writes outbox and event payloads that are stored and
// read back later, possibly by a newer build, so the move must not change their format: rows written
// before it must still read, and rows written after it must look the same. This checks Boot's real,
// auto-configured mapper (the bean the contexts inject), not a hand-built one. The events carry only
// String, Int, Double and Instant, and Instant is the one whose format differs between Jackson setups.
class EventPayloadCompatibilityTest {

    private val runner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration::class.java))

    /** A BookingConfirmed payload exactly as the Jackson 2 mapper wrote it (ISO instants, declared order). */
    private val writtenByJackson2 =
        """{"bookingId":"b-1","hideId":"h-1","observerId":"observer-1",""" +
            """"slotStart":"2026-05-02T08:00:00Z","slotEnd":"2026-05-02T10:00:00Z",""" +
            """"partySize":2,"occurredAt":"2026-05-01T09:00:00Z"}"""

    private val event = BookingConfirmedEvent(
        bookingId = "b-1",
        hideId = "h-1",
        observerId = "observer-1",
        slotStart = Instant.parse("2026-05-02T08:00:00Z"),
        slotEnd = Instant.parse("2026-05-02T10:00:00Z"),
        partySize = 2,
        occurredAt = Instant.parse("2026-05-01T09:00:00Z"),
    )

    @Test
    fun `the injected ObjectMapper is Boot's Jackson 3 JsonMapper`() {
        runner.run { context ->
            assertThat(context.getBean(ObjectMapper::class.java)).isInstanceOf(JsonMapper::class)
        }
    }

    @Test
    fun `a payload written by the Jackson 2 mapper still reads, Kotlin data class and instants included`() {
        runner.run { context ->
            val mapper = context.getBean(ObjectMapper::class.java)
            assertThat(mapper.readValue(writtenByJackson2, BookingConfirmedEvent::class.java)).isEqualTo(event)
        }
    }

    @Test
    fun `a payload written now has the same fields and values as before`() {
        runner.run { context ->
            val mapper = context.getBean(ObjectMapper::class.java)
            val now = mapper.readValue(mapper.writeValueAsString(event), Map::class.java)
            val before = mapper.readValue(writtenByJackson2, Map::class.java)
            // Compared as maps: field order may differ (Jackson 3 can sort properties), meaning may not.
            assertThat(now).isEqualTo(before)
        }
    }
}
