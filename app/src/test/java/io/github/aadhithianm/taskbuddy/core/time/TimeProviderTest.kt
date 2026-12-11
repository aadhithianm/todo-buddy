package io.github.aadhithianm.taskbuddy.core.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TimeProviderTest {
    @Test
    fun `returns instant date time and zone from injected clock`() {
        val zone = ZoneId.of("America/New_York")
        val instant = Instant.parse("2026-12-11T15:30:45Z")
        val provider = TimeProvider(Clock.fixed(instant, zone))

        assertEquals(instant, provider.now())
        assertEquals(LocalDate.of(2026, 12, 11), provider.today())
        assertEquals(LocalTime.of(10, 30, 45), provider.currentTime())
        assertEquals(zone, provider.zone())
    }
}
