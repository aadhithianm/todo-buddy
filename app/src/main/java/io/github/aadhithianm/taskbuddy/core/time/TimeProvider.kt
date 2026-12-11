package io.github.aadhithianm.taskbuddy.core.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TimeProvider(
    val clock: Clock = Clock.systemDefaultZone(),
) {
    fun now(): Instant = clock.instant()

    fun today(): LocalDate = LocalDate.now(clock)

    fun currentTime(): LocalTime = LocalTime.now(clock)

    fun zone(): ZoneId = clock.zone
}
