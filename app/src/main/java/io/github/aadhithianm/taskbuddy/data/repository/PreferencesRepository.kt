package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private val Context.taskBuddyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbuddy_preferences",
)

class PreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val onPreferencesChanged: suspend () -> Unit = {},
) {
    constructor(
        context: Context,
        onPreferencesChanged: suspend () -> Unit = {},
    ) : this(context.applicationContext.taskBuddyDataStore, onPreferencesChanged)

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map(::mapPreferences)

    suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        dataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            val next = transform(current)
            require(next.maxPetNotificationsPerDay >= 0) {
                "Max pet notifications must be non-negative"
            }
            require(next.dayStartHour in 0..MAX_HOUR_OF_DAY) {
                "Day start hour must be between 0 and 23"
            }
            prefs[KEY_SELECTED_PET_ID] = next.selectedPetId
            prefs[KEY_PET_NAME] = next.petName.trim()
            prefs[KEY_STREAK_MODE] = next.streakMode.name
            prefs[KEY_REST_WEEKDAY] = next.restWeekday.name
            if (next.pendingRestWeekday == null) {
                prefs.remove(KEY_PENDING_REST_WEEKDAY)
            } else {
                prefs[KEY_PENDING_REST_WEEKDAY] = next.pendingRestWeekday.name
            }
            if (next.pendingRestWeekdayEffectiveDate == null) {
                prefs.remove(KEY_PENDING_REST_EFFECTIVE_DATE)
            } else {
                prefs[KEY_PENDING_REST_EFFECTIVE_DATE] = next.pendingRestWeekdayEffectiveDate.toString()
            }
            if (next.themeSeedColor == null) {
                prefs.remove(KEY_THEME_SEED_COLOR)
            } else {
                prefs[KEY_THEME_SEED_COLOR] = next.themeSeedColor
            }
            if (next.wallpaperUri == null) {
                prefs.remove(KEY_WALLPAPER_URI)
            } else {
                prefs[KEY_WALLPAPER_URI] = next.wallpaperUri
            }
            prefs[KEY_FONT_KEY] = next.fontKey
            prefs[KEY_DARK_MODE] = next.darkMode.name
            prefs[KEY_DYNAMIC_COLOR] = next.dynamicColorEnabled
            prefs[KEY_REMINDERS_ENABLED] = next.remindersEnabled
            prefs[KEY_MAX_PET_NOTIFICATIONS] = next.maxPetNotificationsPerDay
            prefs[KEY_QUIET_HOURS_START] = next.quietHoursStart.toString()
            prefs[KEY_QUIET_HOURS_END] = next.quietHoursEnd.toString()
            prefs[KEY_DAY_START_HOUR] = next.dayStartHour
            prefs[KEY_REDUCE_MOTION] = next.reduceMotion
            prefs[KEY_QUIET_PET] = next.quietPet
            prefs[KEY_PET_OF_THE_DAY_ENABLED] = next.petOfTheDayEnabled
            prefs[KEY_ONBOARDING_COMPLETED] = next.onboardingCompleted
        }
        onPreferencesChanged()
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences = UserPreferences(
        selectedPetId = prefs[KEY_SELECTED_PET_ID] ?: UserPreferences.DEFAULT_PET_ID,
        petName = prefs[KEY_PET_NAME] ?: UserPreferences.DEFAULT_PET_NAME,
        streakMode = prefs.enumOrDefault(KEY_STREAK_MODE, StreakMode.GENTLE),
        restWeekday = prefs.enumOrDefault(KEY_REST_WEEKDAY, DayOfWeek.SUNDAY),
        pendingRestWeekday = prefs[KEY_PENDING_REST_WEEKDAY]?.let { raw ->
            runCatching { enumValueOf<DayOfWeek>(raw) }.getOrNull()
        },
        pendingRestWeekdayEffectiveDate = prefs[KEY_PENDING_REST_EFFECTIVE_DATE]?.let { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        },
        themeSeedColor = prefs[KEY_THEME_SEED_COLOR],
        wallpaperUri = prefs[KEY_WALLPAPER_URI],
        fontKey = prefs[KEY_FONT_KEY] ?: UserPreferences.DEFAULT_FONT_KEY,
        darkMode = prefs.enumOrDefault(KEY_DARK_MODE, DarkModePreference.SYSTEM),
        dynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: true,
        remindersEnabled = prefs[KEY_REMINDERS_ENABLED] ?: true,
        maxPetNotificationsPerDay = prefs[KEY_MAX_PET_NOTIFICATIONS]
            ?: UserPreferences.DEFAULT_MAX_PET_NOTIFICATIONS,
        quietHoursStart = prefs.timeOrDefault(
            KEY_QUIET_HOURS_START,
            UserPreferences.DEFAULT_QUIET_HOURS_START,
        ),
        quietHoursEnd = prefs.timeOrDefault(
            KEY_QUIET_HOURS_END,
            UserPreferences.DEFAULT_QUIET_HOURS_END,
        ),
        dayStartHour = prefs[KEY_DAY_START_HOUR] ?: 0,
        reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
        quietPet = prefs[KEY_QUIET_PET] ?: false,
        petOfTheDayEnabled = prefs[KEY_PET_OF_THE_DAY_ENABLED] ?: false,
        onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
    )

    private inline fun <reified T : Enum<T>> Preferences.enumOrDefault(
        key: Preferences.Key<String>,
        fallback: T,
    ): T = this[key]?.let { raw -> runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback) }
        ?: fallback

    private fun Preferences.timeOrDefault(
        key: Preferences.Key<String>,
        fallback: LocalTime,
    ): LocalTime = this[key]?.let { raw -> runCatching { LocalTime.parse(raw) }.getOrDefault(fallback) }
        ?: fallback

    private companion object {
        const val MAX_HOUR_OF_DAY = 23

        val KEY_SELECTED_PET_ID = stringPreferencesKey("selected_pet_id")
        val KEY_PET_NAME = stringPreferencesKey("pet_name")
        val KEY_STREAK_MODE = stringPreferencesKey("streak_mode")
        val KEY_REST_WEEKDAY = stringPreferencesKey("rest_weekday")
        val KEY_PENDING_REST_WEEKDAY = stringPreferencesKey("pending_rest_weekday")
        val KEY_PENDING_REST_EFFECTIVE_DATE = stringPreferencesKey("pending_rest_effective_date")
        val KEY_THEME_SEED_COLOR = longPreferencesKey("theme_seed_color")
        val KEY_WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val KEY_FONT_KEY = stringPreferencesKey("font_key")
        val KEY_DARK_MODE = stringPreferencesKey("dark_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val KEY_MAX_PET_NOTIFICATIONS = intPreferencesKey("max_pet_notifications_per_day")
        val KEY_QUIET_HOURS_START = stringPreferencesKey("quiet_hours_start")
        val KEY_QUIET_HOURS_END = stringPreferencesKey("quiet_hours_end")
        val KEY_DAY_START_HOUR = intPreferencesKey("day_start_hour")
        val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEY_QUIET_PET = booleanPreferencesKey("quiet_pet")
        val KEY_PET_OF_THE_DAY_ENABLED = booleanPreferencesKey("pet_of_the_day_enabled")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
