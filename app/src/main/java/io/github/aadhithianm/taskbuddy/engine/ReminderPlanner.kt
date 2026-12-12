package io.github.aadhithianm.taskbuddy.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

data class WakeWindow(
    val start: LocalTime,
    val end: LocalTime,
)

data class QuietHours(
    val start: LocalTime,
    val end: LocalTime,
) {
    fun contains(time: LocalTime): Boolean = when {
        start == end -> false
        start < end -> !time.isBefore(start) && time.isBefore(end)
        else -> !time.isBefore(start) || time.isBefore(end)
    }
}

class ReminderPlanner(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val random: Random = Random.Default,
) {
    fun plan(
        goal: Int,
        logged: Int,
        now: Instant,
        wakeWindow: WakeWindow,
        quietHours: QuietHours,
    ): List<Instant> {
        val remaining = goal - logged
        val hasValidInputs = goal > 0 && remaining > 0 && wakeWindow.start != wakeWindow.end
        if (!hasValidInputs) {
            return emptyList()
        }

        val today = now.atZone(zoneId).toLocalDate()
        val wakeStart = today.atTime(wakeWindow.start).atZone(zoneId).toInstant()
        val wakeEndDate = if (wakeWindow.end.isAfter(wakeWindow.start)) today else today.plusDays(1)
        val wakeEnd = wakeEndDate.atTime(wakeWindow.end).atZone(zoneId).toInstant()

        val earliestStart = maxOf(
            now.plus(Duration.ofMinutes(EDGE_BUFFER_MINUTES)),
            wakeStart,
        )
        val latestEnd = wakeEnd.minus(Duration.ofMinutes(EDGE_BUFFER_MINUTES))

        return if (earliestStart.isAfter(latestEnd)) {
            emptyList()
        } else {
            buildSlots(
                remaining = remaining,
                earliestStart = earliestStart,
                latestEnd = latestEnd,
                quietHours = quietHours,
            )
        }
    }

    private fun buildSlots(
        remaining: Int,
        earliestStart: Instant,
        latestEnd: Instant,
        quietHours: QuietHours,
    ): List<Instant> {
        val spanMillis = Duration.between(earliestStart, latestEnd).toMillis()
        val spanMinutes = spanMillis / MILLIS_PER_MINUTE
        val maxSlotsForWindow = (spanMinutes / MIN_SPACING_MINUTES).toInt() + 1
        val slotCount = minOf(remaining, maxSlotsForWindow)

        val candidates = if (slotCount == 1) {
            val midpoint = earliestStart.plusMillis(spanMillis / 2)
            listOf(applyJitter(midpoint, earliestStart, latestEnd))
        } else {
            (0 until slotCount).map { index ->
                val offsetMillis = (spanMillis * index) / (slotCount - 1)
                val baseSlot = earliestStart.plusMillis(offsetMillis)
                applyJitter(baseSlot, earliestStart, latestEnd)
            }
        }

        return candidates
            .filterNot { instant -> quietHours.contains(instant.atZone(zoneId).toLocalTime()) }
            .sorted()
            .distinct()
    }

    private fun applyJitter(
        base: Instant,
        minBound: Instant,
        maxBound: Instant,
    ): Instant {
        val jitterMillis = random.nextLong(-MAX_JITTER_MILLIS, MAX_JITTER_MILLIS + 1)
        return base.plusMillis(jitterMillis).coerceIn(minBound, maxBound)
    }

    companion object {
        private const val EDGE_BUFFER_MINUTES = 30L
        private const val MIN_SPACING_MINUTES = 30L
        private const val MAX_JITTER_MILLIS = 10L * 60L * 1000L
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
