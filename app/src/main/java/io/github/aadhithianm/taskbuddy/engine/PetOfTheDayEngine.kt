package io.github.aadhithianm.taskbuddy.engine

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

class PetOfTheDayEngine(
    private val clock: Clock,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    fun petForDate(
        roster: List<PetRosterEntry>,
        date: LocalDate = LocalDate.now(clock.withZone(zoneId)),
    ): PetRosterEntry? {
        if (roster.isEmpty()) return null
        val index = Math.floorMod(date.toEpochDay(), roster.size.toLong()).toInt()
        return roster[index]
    }

    fun resolveActivePetId(
        selectedPetId: String,
        petOfTheDayEnabled: Boolean,
        roster: List<PetRosterEntry>,
        date: LocalDate = LocalDate.now(clock.withZone(zoneId)),
    ): String {
        if (!petOfTheDayEnabled) return selectedPetId
        return petForDate(roster = roster, date = date)?.id ?: selectedPetId
    }
}
