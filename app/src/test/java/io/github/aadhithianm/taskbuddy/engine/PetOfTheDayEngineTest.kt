package io.github.aadhithianm.taskbuddy.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class PetOfTheDayEngineTest {
    private val roster = listOf(
        PetRosterEntry(
            id = "mochi",
            displayName = "Mochi",
            species = "Cat",
            defaultName = "Mochi",
            personality = PetPersonality.CHEERY,
            riveAssetPath = "pets/mochi.riv",
        ),
        PetRosterEntry(
            id = "pip",
            displayName = "Pip",
            species = "Penguin",
            defaultName = "Pip",
            personality = PetPersonality.CALM,
            riveAssetPath = "pets/pip.riv",
        ),
        PetRosterEntry(
            id = "clover",
            displayName = "Clover",
            species = "Bunny",
            defaultName = "Clover",
            personality = PetPersonality.CHEEKY,
            riveAssetPath = "pets/clover.riv",
        ),
    )

    @Test
    fun `rotates deterministically across consecutive days`() {
        val clock = Clock.fixed(Instant.parse("2026-12-11T09:00:00Z"), ZoneOffset.UTC)
        val engine = PetOfTheDayEngine(clock = clock, zoneId = ZoneOffset.UTC)

        val day1 = engine.petForDate(roster, LocalDate.of(2026, 12, 11))
        val day2 = engine.petForDate(roster, LocalDate.of(2026, 12, 12))
        val day3 = engine.petForDate(roster, LocalDate.of(2026, 12, 13))
        val day4 = engine.petForDate(roster, LocalDate.of(2026, 12, 14))

        assertEquals(setOf("mochi", "pip", "clover"), setOf(day1?.id, day2?.id, day3?.id))
        assertEquals(day1?.id, day4?.id)
        assertEquals(day1?.id, engine.petForDate(roster)?.id)
    }

    @Test
    fun `returns null for empty roster and respects toggle`() {
        val clock = Clock.fixed(Instant.parse("2026-12-11T09:00:00Z"), ZoneOffset.UTC)
        val engine = PetOfTheDayEngine(clock = clock, zoneId = ZoneOffset.UTC)

        assertNull(engine.petForDate(emptyList()))
        assertEquals(
            "mochi",
            engine.resolveActivePetId(
                selectedPetId = "mochi",
                petOfTheDayEnabled = false,
                roster = roster,
            ),
        )
        val expectedDaily = engine.petForDate(roster)!!.id
        assertEquals(
            expectedDaily,
            engine.resolveActivePetId(
                selectedPetId = "mochi",
                petOfTheDayEnabled = true,
                roster = roster,
            ),
        )
        assertEquals(
            "mochi",
            engine.resolveActivePetId(
                selectedPetId = "mochi",
                petOfTheDayEnabled = true,
                roster = emptyList(),
            ),
        )
    }
}
