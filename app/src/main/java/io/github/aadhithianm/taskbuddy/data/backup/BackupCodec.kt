package io.github.aadhithianm.taskbuddy.data.backup

import io.github.aadhithianm.taskbuddy.data.backup.BackupJsonReaders.requireBackup
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private const val MAX_DAY_START_HOUR = 23

internal object BackupEncoder {
    fun encode(payload: BackupPayload): JSONObject = JSONObject().apply {
        put("schemaVersion", payload.schemaVersion)
        put("exportedAt", payload.exportedAt.toString())
        put("categories", JSONArray(payload.categories.map(::encodeCategory)))
        put("tasks", JSONArray(payload.tasks.map(::encodeTask)))
        put("habits", JSONArray(payload.habits.map(::encodeHabit)))
        put("habitLogs", JSONArray(payload.habitLogs.map(::encodeHabitLog)))
        put("dayRecords", JSONArray(payload.dayRecords.map(::encodeDayRecord)))
        put("streakState", payload.streakState?.let(::encodeStreakState) ?: JSONObject.NULL)
        put("preferences", encodePreferences(payload.preferences))
    }

    private fun encodeCategory(category: Category): JSONObject = JSONObject().apply {
        put("id", category.id)
        put("name", category.name)
        put("colorArgb", category.colorArgb)
        put("iconKey", category.iconKey)
        put("sortOrder", category.sortOrder)
        put("archived", category.archived)
    }

    private fun encodeTask(task: Task): JSONObject = JSONObject().apply {
        put("id", task.id)
        put("title", task.title)
        put("notes", task.notes)
        put("categoryId", task.categoryId ?: JSONObject.NULL)
        put("priority", task.priority.name)
        put("dueDate", task.dueDate?.toString() ?: JSONObject.NULL)
        put("dueTime", task.dueTime?.toString() ?: JSONObject.NULL)
        put("isDone", task.isDone)
        put("doneAt", task.doneAt?.toString() ?: JSONObject.NULL)
        put("createdAt", task.createdAt.toString())
        put("repeatRule", task.repeatRule ?: JSONObject.NULL)
    }

    private fun encodeHabit(habit: Habit): JSONObject = JSONObject().apply {
        put("id", habit.id)
        put("name", habit.name)
        put("kind", habit.kind.name)
        put("dailyGoal", habit.dailyGoal)
        put("unit", habit.unit)
        put("wakeStart", habit.wakeStart.toString())
        put("wakeEnd", habit.wakeEnd.toString())
        put("isPriority", habit.isPriority)
        put("enabled", habit.enabled)
    }

    private fun encodeHabitLog(log: HabitLog): JSONObject = JSONObject().apply {
        put("id", log.id)
        put("habitId", log.habitId)
        put("date", log.date.toString())
        put("count", log.count)
    }

    private fun encodeDayRecord(record: DayRecord): JSONObject = JSONObject().apply {
        put("date", record.date.toString())
        put("opened", record.opened)
        put("prioritySatisfied", record.prioritySatisfied)
        put("status", record.status.name)
    }

    private fun encodeStreakState(state: StreakState): JSONObject = JSONObject().apply {
        put("id", state.id)
        put("current", state.current)
        put("best", state.best)
        put("lastEvaluatedDate", state.lastEvaluatedDate?.toString() ?: JSONObject.NULL)
        put("graceAvailable", state.graceAvailable)
        put("graceProgress", state.graceProgress)
    }

    private fun encodePreferences(prefs: UserPreferences): JSONObject = JSONObject().apply {
        put("selectedPetId", prefs.selectedPetId)
        put("petName", prefs.petName)
        put("streakMode", prefs.streakMode.name)
        put("restWeekday", prefs.restWeekday.name)
        put("pendingRestWeekday", prefs.pendingRestWeekday?.name ?: JSONObject.NULL)
        put(
            "pendingRestWeekdayEffectiveDate",
            prefs.pendingRestWeekdayEffectiveDate?.toString() ?: JSONObject.NULL,
        )
        put("themeSeedColor", prefs.themeSeedColor ?: JSONObject.NULL)
        put("wallpaperUri", prefs.wallpaperUri ?: JSONObject.NULL)
        put("fontKey", prefs.fontKey)
        put("darkMode", prefs.darkMode.name)
        put("dynamicColorEnabled", prefs.dynamicColorEnabled)
        put("remindersEnabled", prefs.remindersEnabled)
        put("maxPetNotificationsPerDay", prefs.maxPetNotificationsPerDay)
        put("quietHoursStart", prefs.quietHoursStart.toString())
        put("quietHoursEnd", prefs.quietHoursEnd.toString())
        put("dayStartHour", prefs.dayStartHour)
        put("reduceMotion", prefs.reduceMotion)
        put("quietPet", prefs.quietPet)
        put("onboardingCompleted", prefs.onboardingCompleted)
    }
}

internal object BackupDecoder {
    fun decode(bytes: ByteArray): ParsedBackup {
        requireBackup(bytes.isNotEmpty()) { "Backup file is empty." }
        requireBackup(bytes.size <= MAX_BACKUP_SIZE_BYTES) {
            "Backup file exceeds the 10 MB size limit."
        }
        val root = try {
            JSONObject(bytes.toString(Charsets.UTF_8))
        } catch (e: JSONException) {
            throw BackupValidationException("Backup file is not valid JSON.", e)
        }

        val schemaVersion = root.requireInt("schemaVersion")
        requireBackup(schemaVersion == BACKUP_SCHEMA_VERSION) {
            "Unsupported backup schemaVersion: $schemaVersion (expected $BACKUP_SCHEMA_VERSION)."
        }

        val exportedAt = root.requireInstant("exportedAt")
        val categories = parseCategories(root.requireArray("categories"))
        val tasks = parseTasks(root.requireArray("tasks"), categories.mapTo(HashSet()) { it.id })
        val habits = parseHabits(root.requireArray("habits"))
        val habitLogs = parseHabitLogs(root.requireArray("habitLogs"), habits.mapTo(HashSet()) { it.id })
        val dayRecords = parseDayRecords(root.requireArray("dayRecords"))
        val streakState = root.optionalObject("streakState")?.let(::parseStreakState)
        val preferences = parsePreferences(root.requireObject("preferences"))

        val payload = BackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            categories = categories,
            tasks = tasks,
            habits = habits,
            habitLogs = habitLogs,
            dayRecords = dayRecords,
            streakState = streakState,
            preferences = preferences,
        )
        val preview = BackupPreview(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            categoryCount = categories.size,
            taskCount = tasks.size,
            habitCount = habits.size,
            dayRecordCount = dayRecords.size,
        )
        return ParsedBackup(preview = preview, payload = payload)
    }

    private fun parseCategories(array: JSONArray): List<Category> {
        val seenIds = HashSet<Long>()
        return List(array.length()) { index ->
            val obj = array.requireObjectAt(index, "categories")
            val id = obj.requirePositiveLong("id")
            requireBackup(seenIds.add(id)) { "Duplicate category id: $id" }
            Category(
                id = id,
                name = obj.requireNonBlankString("name"),
                colorArgb = obj.requireLong("colorArgb"),
                iconKey = obj.requireString("iconKey"),
                sortOrder = obj.requireInt("sortOrder"),
                archived = obj.requireBoolean("archived"),
            )
        }
    }

    private fun parseTasks(array: JSONArray, validCategoryIds: Set<Long>): List<Task> {
        val seenIds = HashSet<Long>()
        return List(array.length()) { index ->
            val obj = array.requireObjectAt(index, "tasks")
            val id = obj.requirePositiveLong("id")
            requireBackup(seenIds.add(id)) { "Duplicate task id: $id" }
            val categoryId = obj.optionalLong("categoryId")
            requireBackup(categoryId == null || categoryId in validCategoryIds) {
                "Task $id references unknown categoryId $categoryId"
            }
            Task(
                id = id,
                title = obj.requireNonBlankString("title"),
                notes = obj.requireString("notes"),
                categoryId = categoryId,
                priority = obj.requireEnum<TaskPriority>("priority"),
                dueDate = obj.optionalLocalDate("dueDate"),
                dueTime = obj.optionalLocalTime("dueTime"),
                isDone = obj.requireBoolean("isDone"),
                doneAt = obj.optionalInstant("doneAt"),
                createdAt = obj.requireInstant("createdAt"),
                repeatRule = obj.optionalString("repeatRule"),
            )
        }
    }

    private fun parseHabits(array: JSONArray): List<Habit> {
        val seenIds = HashSet<Long>()
        return List(array.length()) { index ->
            val obj = array.requireObjectAt(index, "habits")
            val id = obj.requirePositiveLong("id")
            requireBackup(seenIds.add(id)) { "Duplicate habit id: $id" }
            val dailyGoal = obj.requireInt("dailyGoal")
            requireBackup(dailyGoal > 0) { "Habit $id has invalid dailyGoal: $dailyGoal" }
            Habit(
                id = id,
                name = obj.requireNonBlankString("name"),
                kind = obj.requireEnum<HabitKind>("kind"),
                dailyGoal = dailyGoal,
                unit = obj.requireNonBlankString("unit"),
                wakeStart = obj.requireLocalTime("wakeStart"),
                wakeEnd = obj.requireLocalTime("wakeEnd"),
                isPriority = obj.requireBoolean("isPriority"),
                enabled = obj.requireBoolean("enabled"),
            )
        }
    }

    private fun parseHabitLogs(array: JSONArray, validHabitIds: Set<Long>): List<HabitLog> {
        val seenIds = HashSet<Long>()
        return List(array.length()) { index ->
            val obj = array.requireObjectAt(index, "habitLogs")
            val id = obj.requirePositiveLong("id")
            requireBackup(seenIds.add(id)) { "Duplicate habitLog id: $id" }
            val habitId = obj.requirePositiveLong("habitId")
            requireBackup(habitId in validHabitIds) {
                "HabitLog $id references unknown habitId $habitId"
            }
            val count = obj.requireInt("count")
            requireBackup(count >= 0) { "HabitLog $id has negative count: $count" }
            HabitLog(
                id = id,
                habitId = habitId,
                date = obj.requireLocalDate("date"),
                count = count,
            )
        }
    }

    private fun parseDayRecords(array: JSONArray): List<DayRecord> {
        val seenDates = HashSet<LocalDate>()
        return List(array.length()) { index ->
            val obj = array.requireObjectAt(index, "dayRecords")
            val date = obj.requireLocalDate("date")
            requireBackup(seenDates.add(date)) { "Duplicate dayRecord date: $date" }
            DayRecord(
                date = date,
                opened = obj.requireBoolean("opened"),
                prioritySatisfied = obj.requireBoolean("prioritySatisfied"),
                status = obj.requireEnum<DayStatus>("status"),
            )
        }
    }

    private fun parseStreakState(obj: JSONObject): StreakState {
        val id = obj.requireInt("id")
        requireBackup(id == 1) { "Invalid streakState id: $id" }
        val current = obj.requireInt("current")
        val best = obj.requireInt("best")
        val graceProgress = obj.requireInt("graceProgress")
        requireBackup(current >= 0 && best >= 0 && graceProgress >= 0) {
            "StreakState values must be non-negative."
        }
        return StreakState(
            id = id,
            current = current,
            best = best,
            lastEvaluatedDate = obj.optionalLocalDate("lastEvaluatedDate"),
            graceAvailable = obj.requireBoolean("graceAvailable"),
            graceProgress = graceProgress,
        )
    }

    private fun parsePreferences(obj: JSONObject): UserPreferences {
        val maxPetNotifications = obj.requireInt("maxPetNotificationsPerDay")
        requireBackup(maxPetNotifications >= 0) { "maxPetNotificationsPerDay must be non-negative." }
        val dayStartHour = obj.requireInt("dayStartHour")
        requireBackup(dayStartHour in 0..MAX_DAY_START_HOUR) {
            "dayStartHour must be between 0 and $MAX_DAY_START_HOUR."
        }
        return UserPreferences(
            selectedPetId = obj.requireNonBlankString("selectedPetId"),
            petName = obj.requireString("petName").trim(),
            streakMode = obj.requireEnum<StreakMode>("streakMode"),
            restWeekday = obj.requireEnum<DayOfWeek>("restWeekday"),
            pendingRestWeekday = obj.optionalEnum<DayOfWeek>("pendingRestWeekday"),
            pendingRestWeekdayEffectiveDate = obj.optionalLocalDate("pendingRestWeekdayEffectiveDate"),
            themeSeedColor = obj.optionalLong("themeSeedColor"),
            wallpaperUri = obj.optionalString("wallpaperUri"),
            fontKey = obj.requireNonBlankString("fontKey"),
            darkMode = obj.requireEnum<DarkModePreference>("darkMode"),
            dynamicColorEnabled = obj.requireBoolean("dynamicColorEnabled"),
            remindersEnabled = obj.requireBoolean("remindersEnabled"),
            maxPetNotificationsPerDay = maxPetNotifications,
            quietHoursStart = obj.requireLocalTime("quietHoursStart"),
            quietHoursEnd = obj.requireLocalTime("quietHoursEnd"),
            dayStartHour = dayStartHour,
            reduceMotion = obj.requireBoolean("reduceMotion"),
            quietPet = obj.requireBoolean("quietPet"),
            onboardingCompleted = if (obj.has("onboardingCompleted")) {
                obj.requireBoolean("onboardingCompleted")
            } else {
                true
            },
        )
    }
}

internal object BackupJsonReaders {
    fun requireBackup(condition: Boolean, message: () -> String) {
        if (!condition) throw BackupValidationException(message())
    }
}
