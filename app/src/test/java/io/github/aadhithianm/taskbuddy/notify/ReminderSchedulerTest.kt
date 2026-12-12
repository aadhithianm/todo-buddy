package io.github.aadhithianm.taskbuddy.notify

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.ReminderPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderSchedulerTest {
    private val zone = ZoneId.of("UTC")
    private val fixedNow = Instant.parse("2026-12-11T10:00:00Z")
    private val timeProvider = TimeProvider(Clock.fixed(fixedNow, zone))
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: ReminderScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration.Builder().build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
        scheduler = ReminderScheduler(
            workManager = workManager,
            reminderPlanner = ReminderPlanner(zoneId = zone, random = Random(0)),
            timeProvider = timeProvider,
        )
    }

    @Test
    fun scheduleInitialWorkEnqueuesRolloverAndStreakRisk() {
        scheduler.scheduleInitialWork(dayStartHour = 0)

        val rolloverInfos = workManager.getWorkInfosForUniqueWork(ReminderScheduler.UNIQUE_DAY_ROLLOVER).get()
        val streakInfos = workManager.getWorkInfosForUniqueWork(ReminderScheduler.UNIQUE_STREAK_RISK).get()

        assertEquals(1, rolloverInfos.size)
        assertEquals(WorkInfo.State.ENQUEUED, rolloverInfos.first().state)
        assertEquals(1, streakInfos.size)
        assertEquals(WorkInfo.State.ENQUEUED, streakInfos.first().state)
    }

    @Test
    fun scheduleAndCancelTaskReminderManagesUniqueWork() {
        val task = Task(
            id = 42L,
            title = "Read chapter 4",
            dueDate = LocalDate.of(2026, 12, 11),
            dueTime = LocalTime.of(14, 0),
            isDone = false,
            createdAt = fixedNow,
        )

        scheduler.scheduleTaskReminder(task)
        val scheduled = workManager.getWorkInfosForUniqueWork(ReminderScheduler.taskDueWorkName(42L)).get()
        assertEquals(1, scheduled.size)
        assertEquals(WorkInfo.State.ENQUEUED, scheduled.first().state)

        scheduler.scheduleTaskReminder(task.copy(isDone = true))
        val afterDone = workManager.getWorkInfosForUniqueWork(ReminderScheduler.taskDueWorkName(42L)).get()
        assertTrue(afterDone.all { it.state == WorkInfo.State.CANCELLED })
    }

    @Test
    fun replanWaterRemindersSchedulesSlotsAndCancelsWhenDisabled() {
        val habit = Habit(
            id = 1L,
            name = "Water",
            kind = HabitKind.WATER,
            dailyGoal = 4,
            unit = "glasses",
            wakeStart = LocalTime.of(8, 0),
            wakeEnd = LocalTime.of(22, 0),
            enabled = true,
        )
        val prefs = UserPreferences(
            remindersEnabled = true,
            quietHoursStart = LocalTime.of(22, 0),
            quietHoursEnd = LocalTime.of(7, 0),
        )

        val slots = scheduler.replanWaterReminders(habit = habit, loggedToday = 1, prefs = prefs)
        assertEquals(3, slots.size)
        val enqueued = workManager.getWorkInfosByTag(ReminderScheduler.TAG_WATER_REMINDER).get()
            .filter { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(3, enqueued.size)

        val disabledSlots = scheduler.replanWaterReminders(
            habit = habit,
            loggedToday = 1,
            prefs = prefs.copy(remindersEnabled = false),
        )
        assertTrue(disabledSlots.isEmpty())
        val afterDisable = workManager.getWorkInfosByTag(ReminderScheduler.TAG_WATER_REMINDER).get()
            .filter { it.state == WorkInfo.State.ENQUEUED }
        assertTrue(afterDisable.isEmpty())
    }

    @Test
    fun snoozeAndCancelAllRemindersWorkAsExpected() {
        scheduler.snoozeTaskReminder(taskId = 7L, taskTitle = "Lab prep")
        val snoozed = workManager.getWorkInfosForUniqueWork(ReminderScheduler.taskDueWorkName(7L)).get()
        assertEquals(1, snoozed.size)
        assertEquals(WorkInfo.State.ENQUEUED, snoozed.first().state)

        scheduler.cancelAllReminders()
        val afterCancel = workManager.getWorkInfosForUniqueWork(ReminderScheduler.taskDueWorkName(7L)).get()
        assertTrue(afterCancel.all { it.state == WorkInfo.State.CANCELLED })
    }
}
