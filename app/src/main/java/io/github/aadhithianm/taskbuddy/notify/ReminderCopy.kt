package io.github.aadhithianm.taskbuddy.notify

import android.content.Context
import android.content.SharedPreferences
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetAssetParser
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMessageKey
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.QuietHours
import java.io.InputStream
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random

data class ReminderNotificationContent(
    val title: String,
    val body: String,
)

interface ReminderQuotaStore {
    fun petNotificationsSentOn(date: LocalDate): Int
    fun recordPetNotificationSent(date: LocalDate)
    fun lastStreakRiskDate(): LocalDate?
    fun recordStreakRiskSent(date: LocalDate)
}

class SharedPrefsReminderQuotaStore(
    private val prefs: SharedPreferences,
) : ReminderQuotaStore {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    override fun petNotificationsSentOn(date: LocalDate): Int {
        val storedDate = prefs.getString(KEY_PET_COUNT_DATE, null)
        return if (storedDate == date.toString()) {
            prefs.getInt(KEY_PET_COUNT, 0)
        } else {
            0
        }
    }

    override fun recordPetNotificationSent(date: LocalDate) {
        val nextCount = petNotificationsSentOn(date) + 1
        prefs.edit()
            .putString(KEY_PET_COUNT_DATE, date.toString())
            .putInt(KEY_PET_COUNT, nextCount)
            .apply()
    }

    override fun lastStreakRiskDate(): LocalDate? =
        prefs.getString(KEY_STREAK_RISK_DATE, null)?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }

    override fun recordStreakRiskSent(date: LocalDate) {
        prefs.edit()
            .putString(KEY_STREAK_RISK_DATE, date.toString())
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "taskbuddy_reminder_quota"
        const val KEY_PET_COUNT_DATE = "pet_count_date"
        const val KEY_PET_COUNT = "pet_count"
        const val KEY_STREAK_RISK_DATE = "streak_risk_date"
    }
}

class InMemoryReminderQuotaStore : ReminderQuotaStore {
    private var petCountDate: LocalDate? = null
    private var petCount: Int = 0
    private var streakRiskDate: LocalDate? = null

    override fun petNotificationsSentOn(date: LocalDate): Int =
        if (petCountDate == date) petCount else 0

    override fun recordPetNotificationSent(date: LocalDate) {
        val next = petNotificationsSentOn(date) + 1
        petCountDate = date
        petCount = next
    }

    override fun lastStreakRiskDate(): LocalDate? = streakRiskDate

    override fun recordStreakRiskSent(date: LocalDate) {
        streakRiskDate = date
    }
}

class ReminderCopy(
    private val messagesByKey: Map<PetMessageKey, List<String>>,
    private val quotaStore: ReminderQuotaStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val random: Random = Random.Default,
) {
    fun isInQuietHours(
        prefs: UserPreferences,
        now: Instant = clock.instant(),
    ): Boolean {
        val localTime = now.atZone(clock.zone).toLocalTime()
        return QuietHours(prefs.quietHoursStart, prefs.quietHoursEnd).contains(localTime)
    }

    fun canSendPetNotification(
        prefs: UserPreferences,
        now: Instant = clock.instant(),
    ): Boolean {
        if (!prefs.remindersEnabled || isInQuietHours(prefs, now)) return false
        val today = now.atZone(clock.zone).toLocalDate()
        return quotaStore.petNotificationsSentOn(today) < prefs.maxPetNotificationsPerDay
    }

    fun canSendStreakRiskNotification(
        prefs: UserPreferences,
        now: Instant = clock.instant(),
    ): Boolean {
        if (!canSendPetNotification(prefs, now)) return false
        val today = now.atZone(clock.zone).toLocalDate()
        return quotaStore.lastStreakRiskDate() != today
    }

    fun canSendHabitNotification(
        prefs: UserPreferences,
        now: Instant = clock.instant(),
    ): Boolean = prefs.remindersEnabled && !isInQuietHours(prefs, now)

    fun recordPetNotificationSent(now: Instant = clock.instant()) {
        quotaStore.recordPetNotificationSent(now.atZone(clock.zone).toLocalDate())
    }

    fun recordStreakRiskSent(now: Instant = clock.instant()) {
        val today = now.atZone(clock.zone).toLocalDate()
        quotaStore.recordStreakRiskSent(today)
        quotaStore.recordPetNotificationSent(today)
    }

    fun taskDueCopy(
        petName: String,
        personality: PetPersonality,
        taskTitle: String,
        quietPet: Boolean,
    ): ReminderNotificationContent {
        val cleanTitle = taskTitle.trim().ifEmpty { FALLBACK_TASK_TITLE }
        if (quietPet) {
            return ReminderNotificationContent(
                title = "Task due",
                body = cleanTitle,
            )
        }
        val template = pickMessage(
            eventKey = PetEvent.CheeringOn().key,
            mood = PetEmotion.CHEERING_ON,
            personality = personality,
        )
        val body = template
            ?.replace(TOKEN_TASK_TITLE, cleanTitle)
            ?.replace(TOKEN_COUNT, "1")
            ?: "Time for $cleanTitle!"
        return ReminderNotificationContent(
            title = "$petName • Task reminder",
            body = body,
        )
    }

    fun streakRiskCopy(
        petName: String,
        personality: PetPersonality,
        remainingPriorityCount: Int,
        currentStreak: Int,
        quietPet: Boolean,
    ): ReminderNotificationContent {
        val safeCount = remainingPriorityCount.coerceAtLeast(1)
        if (quietPet) {
            val streakSuffix = if (currentStreak > 0) " ($currentStreak-day streak)" else ""
            return ReminderNotificationContent(
                title = "Streak check-in$streakSuffix",
                body = "$safeCount priority item(s) left today.",
            )
        }
        val template = pickMessage(
            eventKey = PetEvent.PriorityPendingLate(safeCount).key,
            mood = PetEmotion.WORRIED,
            personality = personality,
        )
        val body = template
            ?.replace(TOKEN_COUNT, safeCount.toString())
            ?: "$safeCount priority item left today."
        return ReminderNotificationContent(
            title = "$petName • Streak check-in",
            body = body,
        )
    }

    fun waterHabitCopy(
        petName: String,
        personality: PetPersonality,
        logged: Int,
        goal: Int,
        quietPet: Boolean,
    ): ReminderNotificationContent {
        val remaining = (goal - logged).coerceAtLeast(1)
        if (quietPet) {
            return ReminderNotificationContent(
                title = "Water reminder",
                body = "$logged/$goal glasses logged today.",
            )
        }
        val body = when (personality) {
            PetPersonality.CHEERY -> "Sip break! $remaining glass(es) left to hit $goal today."
            PetPersonality.CALM -> "Gentle water check-in: $logged of $goal glasses so far."
            PetPersonality.CHEEKY -> "Hydration tax! $remaining glass(es) left for your $goal goal."
        }
        return ReminderNotificationContent(
            title = "$petName • Water check-in",
            body = body,
        )
    }

    private fun pickMessage(
        eventKey: String,
        mood: PetEmotion,
        personality: PetPersonality,
    ): String? {
        val exact = PetMessageKey(eventKey = eventKey, mood = mood, personality = personality)
        val pool = messagesByKey[exact]
            ?: messagesByKey.entries.firstOrNull { (key, list) ->
                key.eventKey == eventKey && key.personality == personality && list.isNotEmpty()
            }?.value
        return if (pool.isNullOrEmpty()) null else pool[random.nextInt(pool.size)]
    }

    companion object {
        private const val TOKEN_TASK_TITLE = "{taskTitle}"
        private const val TOKEN_COUNT = "{count}"
        private const val FALLBACK_TASK_TITLE = "your task"

        fun fromJson(
            inputStream: InputStream,
            quotaStore: ReminderQuotaStore,
            clock: Clock = Clock.systemDefaultZone(),
            random: Random = Random.Default,
        ): ReminderCopy = ReminderCopy(
            messagesByKey = PetAssetParser.parseMessages(inputStream),
            quotaStore = quotaStore,
            clock = clock,
            random = random,
        )
    }
}
