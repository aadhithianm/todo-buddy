package io.github.aadhithianm.taskbuddy.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime

class PreferencesRepositoryTest {
    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            updated
        }
    }

    @Test
    fun `emits expected defaults initially`() = runTest {
        val repository = PreferencesRepository(InMemoryPreferencesDataStore())
        val prefs = repository.preferences.first()
        assertEquals(UserPreferences(), prefs)
    }

    @Test
    fun `falls back to defaults on IOException`() = runTest {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("Disk read failed") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
                emptyPreferences()
        }
        val repository = PreferencesRepository(failingDataStore)
        assertEquals(UserPreferences(), repository.preferences.first())
    }

    @Test
    fun `updates and clears preferences`() = runTest {
        val repository = PreferencesRepository(InMemoryPreferencesDataStore())
        repository.update {
            it.copy(
                selectedPetId = "duck",
                petName = "  Pip  ",
                streakMode = StreakMode.REST_DAY,
                restWeekday = DayOfWeek.FRIDAY,
                themeSeedColor = 0xFF8844FF,
                wallpaperUri = "content://media/wallpaper.webp",
                fontKey = "nunito",
                darkMode = DarkModePreference.DARK,
                dynamicColorEnabled = false,
                remindersEnabled = false,
                maxPetNotificationsPerDay = 5,
                quietHoursStart = LocalTime.of(23, 0),
                quietHoursEnd = LocalTime.of(8, 0),
                dayStartHour = 4,
                reduceMotion = true,
                quietPet = true,
                petOfTheDayEnabled = true,
            )
        }

        val updated = repository.preferences.first()
        assertEquals("duck", updated.selectedPetId)
        assertEquals("Pip", updated.petName)
        assertEquals(StreakMode.REST_DAY, updated.streakMode)
        assertEquals(DayOfWeek.FRIDAY, updated.restWeekday)
        assertEquals(0xFF8844FF, updated.themeSeedColor)
        assertEquals("content://media/wallpaper.webp", updated.wallpaperUri)
        assertEquals("nunito", updated.fontKey)
        assertEquals(DarkModePreference.DARK, updated.darkMode)
        assertEquals(false, updated.dynamicColorEnabled)
        assertEquals(false, updated.remindersEnabled)
        assertEquals(5, updated.maxPetNotificationsPerDay)
        assertEquals(LocalTime.of(23, 0), updated.quietHoursStart)
        assertEquals(LocalTime.of(8, 0), updated.quietHoursEnd)
        assertEquals(4, updated.dayStartHour)
        assertEquals(true, updated.reduceMotion)
        assertEquals(true, updated.quietPet)
        assertEquals(true, updated.petOfTheDayEnabled)

        repository.update { it.copy(themeSeedColor = null, wallpaperUri = null) }
        val cleared = repository.preferences.first()
        assertNull(cleared.themeSeedColor)
        assertNull(cleared.wallpaperUri)
    }

    @Test
    fun `rejects invalid numeric bounds`() = runTest {
        val repository = PreferencesRepository(InMemoryPreferencesDataStore())
        val badNotifications = runCatching {
            repository.update { it.copy(maxPetNotificationsPerDay = -1) }
        }
        assertTrue(badNotifications.exceptionOrNull() is IllegalArgumentException)

        val badHourLow = runCatching {
            repository.update { it.copy(dayStartHour = -1) }
        }
        assertTrue(badHourLow.exceptionOrNull() is IllegalArgumentException)

        val badHourHigh = runCatching {
            repository.update { it.copy(dayStartHour = 24) }
        }
        assertTrue(badHourHigh.exceptionOrNull() is IllegalArgumentException)
    }
}
