package io.github.aadhithianm.taskbuddy.data.repository

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class UserPreferences(
    val selectedPetId: String = DEFAULT_PET_ID,
    val petName: String = DEFAULT_PET_NAME,
    val streakMode: StreakMode = StreakMode.GENTLE,
    val restWeekday: DayOfWeek = DayOfWeek.SUNDAY,
    val pendingRestWeekday: DayOfWeek? = null,
    val pendingRestWeekdayEffectiveDate: LocalDate? = null,
    val themeSeedColor: Long? = null,
    val wallpaperUri: String? = null,
    val fontKey: String = DEFAULT_FONT_KEY,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val maxPetNotificationsPerDay: Int = DEFAULT_MAX_PET_NOTIFICATIONS,
    val quietHoursStart: LocalTime = DEFAULT_QUIET_HOURS_START,
    val quietHoursEnd: LocalTime = DEFAULT_QUIET_HOURS_END,
    val dayStartHour: Int = 0,
    val reduceMotion: Boolean = false,
    val quietPet: Boolean = false,
    val petOfTheDayEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    companion object {
        const val DEFAULT_PET_ID = "momo"
        const val DEFAULT_PET_NAME = "Momo"
        const val DEFAULT_FONT_KEY = "system"
        const val DEFAULT_MAX_PET_NOTIFICATIONS = 3
        val DEFAULT_QUIET_HOURS_START: LocalTime = LocalTime.of(22, 0)
        val DEFAULT_QUIET_HOURS_END: LocalTime = LocalTime.of(7, 0)
    }
}
