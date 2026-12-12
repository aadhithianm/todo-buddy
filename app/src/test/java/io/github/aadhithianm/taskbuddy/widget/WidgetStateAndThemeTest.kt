package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePresets
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetStateAndThemeTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today: LocalDate = LocalDate.of(2026, 12, 11)
    private val fixedInstant: Instant = Instant.parse("2026-12-11T10:00:00Z")

    @Test
    fun mapTodayTasksOrdersPriorityAndExcludesFutureTasks() {
        val tasks = listOf(
            Task(
                id = 1L,
                title = "Tomorrow task",
                priority = TaskPriority.HIGH,
                dueDate = today.plusDays(1),
                createdAt = fixedInstant,
            ),
            Task(
                id = 2L,
                title = "Completed today",
                priority = TaskPriority.HIGH,
                dueDate = today,
                isDone = true,
                doneAt = fixedInstant,
                createdAt = fixedInstant,
            ),
            Task(
                id = 3L,
                title = "Medium today",
                priority = TaskPriority.MEDIUM,
                dueDate = today,
                dueTime = LocalTime.of(14, 30),
                createdAt = fixedInstant,
            ),
            Task(
                id = 4L,
                title = "Priority overdue",
                priority = TaskPriority.HIGH,
                dueDate = today.minusDays(1),
                createdAt = fixedInstant,
            ),
            Task(
                id = 5L,
                title = "Completed overdue",
                priority = TaskPriority.HIGH,
                dueDate = today.minusDays(1),
                isDone = true,
                doneAt = fixedInstant,
                createdAt = fixedInstant,
            ),
        )

        val state = WidgetStateMapper.mapTodayTasks(tasks = tasks, today = today, maxVisibleTasks = 5)

        assertEquals(1, state.completedCount)
        assertEquals(3, state.totalCount)
        assertEquals(listOf(4L, 3L, 2L), state.tasks.map { it.id })
        assertTrue(state.tasks.first().isPriority)
        assertEquals("14:30", state.tasks[1].dueTimeLabel)
    }

    @Test
    fun mapPetStreakResolvesSelectedPetMoodAndStreakCounts() {
        val roster = listOf(
            PetRosterEntry("momo", "Momo", "Cat", "Momo", PetPersonality.CHEERY, "pets/momo.riv"),
            PetRosterEntry("pip", "Pip", "Fox", "Pip", PetPersonality.CHEEKY, "pets/pip.riv"),
        )
        val tasks = listOf(
            Task(
                id = 10L,
                title = "Finish lab",
                priority = TaskPriority.HIGH,
                dueDate = today,
                isDone = true,
                doneAt = fixedInstant,
                createdAt = fixedInstant,
            ),
        )
        val moodEngine = PetMoodEngine(
            clock = Clock.fixed(fixedInstant, ZoneOffset.UTC),
            zoneId = ZoneOffset.UTC,
        )
        val state = WidgetStateMapper.mapPetStreak(
            PetStreakInput(
                prefs = UserPreferences(selectedPetId = "pip", petName = "Momo"),
                roster = roster,
                streakState = StreakState(current = 7, best = 12),
                tasks = tasks,
                today = today,
                todayRecord = DayRecord(today, opened = true, prioritySatisfied = true, status = DayStatus.PENDING),
                waterGoalHit = true,
                moodEngine = moodEngine,
            ),
        )

        assertEquals("Pip", state.petName)
        assertEquals("Fox", state.petSpecies)
        assertEquals(PetEmotion.EXCITED, state.mood)
        assertEquals("Excited", state.moodLabel)
        assertEquals(7, state.currentStreak)
        assertEquals(12, state.bestStreak)
    }

    @Test
    fun mapWaterQuickAddFallsBackToDefaultGoalAndUnit() {
        val fallbackState = WidgetStateMapper.mapWaterQuickAdd(habit = null, log = null)
        assertEquals(0, fallbackState.count)
        assertEquals(HabitRepository.DEFAULT_WATER_GOAL, fallbackState.goal)
        assertEquals(HabitRepository.DEFAULT_WATER_UNIT, fallbackState.unit)

        val customHabit = Habit(
            id = 1L,
            name = "Water",
            kind = HabitKind.WATER,
            dailyGoal = 10,
            unit = "cups",
            wakeStart = LocalTime.of(8, 0),
            wakeEnd = LocalTime.of(22, 0),
        )
        val log = HabitLog(id = 2L, habitId = 1L, date = today, count = 4)
        val customState = WidgetStateMapper.mapWaterQuickAdd(habit = customHabit, log = log)
        assertEquals(4, customState.count)
        assertEquals(10, customState.goal)
        assertEquals("cups", customState.unit)
    }

    @Test
    fun widgetThemeHonorsPresetSeedAndDarkModePreference() {
        val sagePreset = ThemePresets.palettes.first { it.id == ThemePresets.PRESET_SAGE_PEACH_ID }

        val systemSchemes = WidgetTheme.resolveColorSchemes(
            context = context,
            prefs = UserPreferences(
                themeSeedColor = sagePreset.seedColor,
                darkMode = DarkModePreference.SYSTEM,
                dynamicColorEnabled = false,
            ),
        )
        assertFalse(systemSchemes.isDynamicColorActive)
        assertEquals(sagePreset.lightColorScheme.primary, systemSchemes.light.primary)
        assertEquals(sagePreset.darkColorScheme.primary, systemSchemes.dark.primary)
        assertNotEquals(systemSchemes.light.background, systemSchemes.dark.background)

        val forcedDark = WidgetTheme.resolveColorSchemes(
            context = context,
            prefs = UserPreferences(
                themeSeedColor = sagePreset.seedColor,
                darkMode = DarkModePreference.DARK,
                dynamicColorEnabled = false,
            ),
        )
        assertEquals(sagePreset.darkColorScheme.primary, forcedDark.light.primary)
        assertEquals(sagePreset.darkColorScheme.primary, forcedDark.dark.primary)

        val forcedLight = WidgetTheme.resolveColorSchemes(
            context = context,
            prefs = UserPreferences(
                themeSeedColor = sagePreset.seedColor,
                darkMode = DarkModePreference.LIGHT,
                dynamicColorEnabled = false,
            ),
        )
        assertEquals(sagePreset.lightColorScheme.primary, forcedLight.light.primary)
        assertEquals(sagePreset.lightColorScheme.primary, forcedLight.dark.primary)
    }
}
