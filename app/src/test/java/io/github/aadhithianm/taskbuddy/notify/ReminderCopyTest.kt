package io.github.aadhithianm.taskbuddy.notify

import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetMessageKey
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

class ReminderCopyTest {
    private val zone = ZoneId.of("UTC")
    private val sampleMessages = mapOf(
        PetMessageKey("CHEERING_ON", PetEmotion.CHEERING_ON, PetPersonality.CHEERY) to
            listOf("Cheering you on with {taskTitle}!"),
        PetMessageKey("PRIORITY_PENDING_LATE", PetEmotion.WORRIED, PetPersonality.CALM) to
            listOf("Gentle reminder: {count} key task still open."),
    )

    @Test
    fun taskDueCopySubstitutesTitleAndRespectsQuietPet() {
        val copy = ReminderCopy(
            messagesByKey = sampleMessages,
            quotaStore = InMemoryReminderQuotaStore(),
            clock = Clock.fixed(Instant.parse("2026-12-11T10:00:00Z"), zone),
            random = Random(0),
        )

        val petCopy = copy.taskDueCopy(
            petName = "Momo",
            personality = PetPersonality.CHEERY,
            taskTitle = "Submit lab report",
            quietPet = false,
        )
        assertEquals("Momo • Task reminder", petCopy.title)
        assertEquals("Cheering you on with Submit lab report!", petCopy.body)

        val quietCopy = copy.taskDueCopy(
            petName = "Momo",
            personality = PetPersonality.CHEERY,
            taskTitle = "Submit lab report",
            quietPet = true,
        )
        assertEquals("Task due", quietCopy.title)
        assertEquals("Submit lab report", quietCopy.body)
    }

    @Test
    fun streakRiskCopySubstitutesCountAndRespectsQuietPet() {
        val copy = ReminderCopy(
            messagesByKey = sampleMessages,
            quotaStore = InMemoryReminderQuotaStore(),
            clock = Clock.fixed(Instant.parse("2026-12-11T19:00:00Z"), zone),
            random = Random(0),
        )

        val petCopy = copy.streakRiskCopy(
            petName = "Biscuit",
            personality = PetPersonality.CALM,
            remainingPriorityCount = 2,
            currentStreak = 5,
            quietPet = false,
        )
        assertEquals("Biscuit • Streak check-in", petCopy.title)
        assertEquals("Gentle reminder: 2 key task still open.", petCopy.body)

        val quietCopy = copy.streakRiskCopy(
            petName = "Biscuit",
            personality = PetPersonality.CALM,
            remainingPriorityCount = 2,
            currentStreak = 5,
            quietPet = true,
        )
        assertEquals("Streak check-in (5-day streak)", quietCopy.title)
        assertEquals("2 priority item(s) left today.", quietCopy.body)
    }

    @Test
    fun quietHoursBlocksOvernightWindow() {
        val copy = ReminderCopy(
            messagesByKey = sampleMessages,
            quotaStore = InMemoryReminderQuotaStore(),
            clock = Clock.fixed(Instant.parse("2026-12-11T23:30:00Z"), zone),
        )
        val prefs = UserPreferences(
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
        )

        assertTrue(copy.isInQuietHours(prefs, Instant.parse("2026-12-11T23:30:00Z")))
        assertTrue(copy.isInQuietHours(prefs, Instant.parse("2026-12-12T06:59:00Z")))
        assertFalse(copy.isInQuietHours(prefs, Instant.parse("2026-12-12T07:00:00Z")))
        assertFalse(copy.isInQuietHours(prefs, Instant.parse("2026-12-11T15:00:00Z")))
    }

    @Test
    fun dailyPetCapAndHabitsSeparate() {
        val quota = InMemoryReminderQuotaStore()
        val day1 = Instant.parse("2026-12-11T12:00:00Z")
        val day2 = Instant.parse("2026-12-12T12:00:00Z")
        val copy = ReminderCopy(
            messagesByKey = sampleMessages,
            quotaStore = quota,
            clock = Clock.fixed(day1, zone),
        )
        val prefs = UserPreferences(maxPetNotificationsPerDay = 2)

        assertTrue(copy.canSendPetNotification(prefs, day1))
        copy.recordPetNotificationSent(day1)
        assertTrue(copy.canSendPetNotification(prefs, day1))
        copy.recordPetNotificationSent(day1)

        assertFalse(copy.canSendPetNotification(prefs, day1))
        assertTrue(copy.canSendHabitNotification(prefs, day1))
        assertTrue(copy.canSendPetNotification(prefs, day2))
    }

    @Test
    fun streakRiskAllowsAtMostOncePerDay() {
        val quota = InMemoryReminderQuotaStore()
        val day1 = Instant.parse("2026-12-11T19:00:00Z")
        val day2 = Instant.parse("2026-12-12T19:00:00Z")
        val copy = ReminderCopy(
            messagesByKey = sampleMessages,
            quotaStore = quota,
            clock = Clock.fixed(day1, zone),
        )
        val prefs = UserPreferences(maxPetNotificationsPerDay = 5)

        assertTrue(copy.canSendStreakRiskNotification(prefs, day1))
        copy.recordStreakRiskSent(day1)
        assertFalse(copy.canSendStreakRiskNotification(prefs, day1))
        assertTrue(copy.canSendStreakRiskNotification(prefs, day2))
    }
}
