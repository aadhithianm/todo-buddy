package io.github.aadhithianm.taskbuddy

import android.app.Application
import android.content.Context
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.engine.PetAssetParser
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry

private const val PET_ROSTER_ASSET = "pets.json"
private const val PET_MESSAGES_ASSET = "pet_messages.json"

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val timeProvider: TimeProvider by lazy { TimeProvider() }
    val database: TaskBuddyDatabase by lazy { TaskBuddyDatabase.build(appContext) }
    val taskRepository: TaskRepository by lazy {
        TaskRepository(
            taskDao = database.taskDao(),
            timeProvider = timeProvider,
        )
    }
    val categoryRepository: CategoryRepository by lazy {
        CategoryRepository(categoryDao = database.categoryDao())
    }
    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(appContext)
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
}

class TaskBuddyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
