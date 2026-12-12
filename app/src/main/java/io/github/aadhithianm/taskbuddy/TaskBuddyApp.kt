package io.github.aadhithianm.taskbuddy

import android.app.Application
import android.content.Context
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.backup.BackupRepository
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.engine.PetAssetParser
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetOfTheDayEngine
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.engine.ReminderPlanner
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import io.github.aadhithianm.taskbuddy.notify.ReminderChannels
import io.github.aadhithianm.taskbuddy.notify.ReminderCopy
import io.github.aadhithianm.taskbuddy.notify.ReminderQuotaStore
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import io.github.aadhithianm.taskbuddy.notify.SharedPrefsReminderQuotaStore
import io.github.aadhithianm.taskbuddy.widget.WidgetUpdater
import kotlinx.coroutines.flow.first
import java.util.concurrent.atomic.AtomicBoolean

private const val PET_ROSTER_ASSET = "pets.json"
private const val PET_MESSAGES_ASSET = "pet_messages.json"

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val initialWorkScheduled = AtomicBoolean(false)

    val timeProvider: TimeProvider by lazy { TimeProvider() }
    val database: TaskBuddyDatabase by lazy { TaskBuddyDatabase.build(appContext) }
    val taskRepository: TaskRepository by lazy {
        TaskRepository(
            taskDao = database.taskDao(),
            timeProvider = timeProvider,
            onTasksChanged = { WidgetUpdater.updateTasksAndPet(appContext) },
            subtaskDao = database.subtaskDao(),
        )
    }
    val categoryRepository: CategoryRepository by lazy {
        CategoryRepository(categoryDao = database.categoryDao())
    }
    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(
            context = appContext,
            onPreferencesChanged = { WidgetUpdater.updateAll(appContext) },
        )
    }
    val petRoster: List<PetRosterEntry> by lazy {
        appContext.assets.open(PET_ROSTER_ASSET).use(PetAssetParser::parseRoster)
    }
    val petMoodEngine: PetMoodEngine by lazy {
        PetMoodEngine(clock = timeProvider.clock)
    }
    val petMessageEngine: PetMessageEngine by lazy {
        appContext.assets.open(PET_MESSAGES_ASSET).use { stream ->
            PetMessageEngine.fromJson(inputStream = stream, clock = timeProvider.clock)
        }
    }
    val streakEngine: StreakEngine by lazy {
        StreakEngine(clock = timeProvider.clock, zoneId = timeProvider.zone())
    }
    val rewardsEngine: RewardsEngine by lazy {
        RewardsEngine()
    }
    val petOfTheDayEngine: PetOfTheDayEngine by lazy {
        PetOfTheDayEngine(clock = timeProvider.clock, zoneId = timeProvider.zone())
    }
    val rewardsRepository: RewardsRepository by lazy {
        RewardsRepository(
            context = appContext,
            rewardsEngine = rewardsEngine,
        )
    }
    val reminderPlanner: ReminderPlanner by lazy {
        ReminderPlanner(zoneId = timeProvider.zone())
    }
    val habitRepository: HabitRepository by lazy {
        HabitRepository(
            habitDao = database.habitDao(),
            habitLogDao = database.habitLogDao(),
            timeProvider = timeProvider,
            onHabitsChanged = { WidgetUpdater.updateWaterAndPet(appContext) },
        )
    }
    val streakRepository: StreakRepository by lazy {
        StreakRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            streakEngine = streakEngine,
            onStreakChanged = { WidgetUpdater.updatePet(appContext) },
        )
    }
    val reminderQuotaStore: ReminderQuotaStore by lazy {
        SharedPrefsReminderQuotaStore(appContext)
    }
    val reminderCopy: ReminderCopy by lazy {
        appContext.assets.open(PET_MESSAGES_ASSET).use { stream ->
            ReminderCopy.fromJson(
                inputStream = stream,
                quotaStore = reminderQuotaStore,
                clock = timeProvider.clock,
            )
        }
    }
    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(
            context = appContext,
            reminderPlanner = reminderPlanner,
            timeProvider = timeProvider,
        )
    }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            timeProvider = timeProvider,
            onRestored = { WidgetUpdater.updateAll(appContext) },
        )
    }

    suspend fun ensureInitialWorkScheduled() {
        if (!initialWorkScheduled.compareAndSet(false, true)) return
        ReminderChannels.ensureChannels(appContext)
        val prefs = preferencesRepository.preferences.first()
        reminderScheduler.scheduleInitialWork(dayStartHour = prefs.dayStartHour)
    }
}

class TaskBuddyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
