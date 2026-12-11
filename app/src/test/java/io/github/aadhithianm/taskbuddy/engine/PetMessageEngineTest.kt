package io.github.aadhithianm.taskbuddy.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

class PetMessageEngineTest {
    private class MutableClock(
        private var currentInstant: Instant,
    ) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = currentInstant

        fun advanceBy(duration: Duration) {
            currentInstant = currentInstant.plus(duration)
        }
    }

    private fun readAsset(relativePath: String): String {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate asset $relativePath from ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun `pets json parses all three v1 pets with expected personalities`() {
        val roster = PetAssetParser.parseRoster(readAsset("pets.json"))
        assertEquals(3, roster.size)

        val byId = roster.associateBy { it.id }
        assertEquals("Cat", byId["mochi"]?.species)
        assertEquals(PetPersonality.CHEERY, byId["mochi"]?.personality)
        assertEquals("Penguin", byId["pip"]?.species)
        assertEquals(PetPersonality.CALM, byId["pip"]?.personality)
        assertEquals("Bunny", byId["clover"]?.species)
        assertEquals(PetPersonality.CHEEKY, byId["clover"]?.personality)
        assertTrue(roster.all { it.riveAssetPath.endsWith(".riv") })
    }

    @Test
    fun `pet_messages json has at least 5 warm variants at most 60 chars per key`() {
        val messages = PetAssetParser.parseMessages(readAsset("pet_messages.json"))
        assertTrue(messages.isNotEmpty())

        val forbiddenWords = listOf(
            "lazy",
            "pathetic",
            "disappointed",
            "ashamed",
            "failure",
            "useless",
            "shame",
            "guilty",
        )

        for ((key, variants) in messages) {
            assertTrue("Expected >= 5 variants for $key, got ${variants.size}", variants.size >= 5)
            for (variant in variants) {
                assertTrue("Blank message in $key", variant.isNotBlank())
                assertTrue(
                    "Message exceeds 60 chars (${variant.length}) in $key: $variant",
                    variant.length <= PetMessageEngine.MAX_MESSAGE_LENGTH,
                )
                val lower = variant.lowercase()
                for (bad in forbiddenWords) {
                    assertFalse("Guilt-tripping word '$bad' found in $key: $variant", lower.contains(bad))
                }
            }
        }
    }

    @Test
    fun `90 second bubble cooldown blocks rapid messages and allows after 90 seconds`() {
        val clock = MutableClock(Instant.parse("2026-12-11T12:00:00Z"))
        val engine = PetMessageEngine.fromJson(
            json = readAsset("pet_messages.json"),
            clock = clock,
            random = Random(42),
        )

        val first = engine.nextMessage(
            event = PetEvent.PetTapped,
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CHEERY,
        )
        assertNotNull(first)

        clock.advanceBy(Duration.ofSeconds(89))
        val blocked = engine.nextMessage(
            event = PetEvent.TaskCompleted("Read notes"),
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CHEERY,
        )
        assertNull(blocked)

        clock.advanceBy(Duration.ofSeconds(1))
        val allowed = engine.nextMessage(
            event = PetEvent.TaskCompleted("Read notes"),
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CHEERY,
        )
        assertNotNull(allowed)
    }

    @Test
    fun `quietPet mutes all bubbles without consuming cooldown`() {
        val clock = MutableClock(Instant.parse("2026-12-11T12:00:00Z"))
        val engine = PetMessageEngine.fromJson(
            json = readAsset("pet_messages.json"),
            clock = clock,
            random = Random(7),
        )

        val muted = engine.nextMessage(
            event = PetEvent.PetTapped,
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CALM,
            quietPet = true,
        )
        assertNull(muted)

        val unmuted = engine.nextMessage(
            event = PetEvent.PetTapped,
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CALM,
            quietPet = false,
        )
        assertNotNull(unmuted)
    }

    @Test
    fun `substitutes taskTitle and count and clamps long task titles to 60 chars`() {
        val clock = MutableClock(Instant.parse("2026-12-11T12:00:00Z"))
        val customMessages = mapOf(
            PetMessageKey("TASK_COMPLETED", PetEmotion.HAPPY, PetPersonality.CHEERY) to
                listOf("Yay! {taskTitle} is all done!"),
            PetMessageKey("PRIORITY_PENDING_LATE", PetEmotion.WORRIED, PetPersonality.CALM) to
                listOf("{count} priority remains. Even a start counts."),
        )
        val engine = PetMessageEngine(customMessages, clock = clock, random = Random(1))

        val longTitle = "Finish organic chemistry lab report and review all fifty practice problems"
        val formattedTask = engine.nextMessage(
            event = PetEvent.TaskCompleted(longTitle),
            mood = PetEmotion.HAPPY,
            personality = PetPersonality.CHEERY,
        )
        assertNotNull(formattedTask)
        assertTrue(formattedTask!!.length <= PetMessageEngine.MAX_MESSAGE_LENGTH)
        assertFalse(formattedTask.contains("{taskTitle}"))
        assertTrue(formattedTask.startsWith("Yay! "))

        clock.advanceBy(Duration.ofSeconds(90))
        val formattedCount = engine.nextMessage(
            event = PetEvent.PriorityPendingLate(count = 3),
            mood = PetEmotion.WORRIED,
            personality = PetPersonality.CALM,
        )
        assertEquals("3 priority remains. Even a start counts.", formattedCount)
    }

    @Test
    fun `null taskTitle never leaves raw placeholder in output`() {
        val clock = MutableClock(Instant.parse("2026-12-11T12:00:00Z"))
        val engine = PetMessageEngine.fromJson(
            json = readAsset("pet_messages.json"),
            clock = clock,
            random = Random(99),
        )

        repeat(5) {
            val message = engine.nextMessage(
                event = PetEvent.TaskCompleted(taskTitle = null),
                mood = PetEmotion.HAPPY,
                personality = PetPersonality.CHEEKY,
            )
            assertNotNull(message)
            assertFalse(message!!.contains("{taskTitle}"))
            assertTrue(message.length <= PetMessageEngine.MAX_MESSAGE_LENGTH)
            clock.advanceBy(Duration.ofSeconds(90))
        }
    }
}
