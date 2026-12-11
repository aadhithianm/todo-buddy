package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMessageKey
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class PetRoomViewModelTest {
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var mutableClock: MutableClock

    private val roster = listOf(
        PetRosterEntry(
            id = "mochi",
            displayName = "Mochi",
            species = "Cat",
            defaultName = "Mochi",
            personality = PetPersonality.CHEERY,
            riveAssetPath = "pets/mochi.riv",
        ),
        PetRosterEntry(
            id = "pip",
            displayName = "Pip",
            species = "Penguin",
            defaultName = "Pip",
            personality = PetPersonality.CALM,
            riveAssetPath = "pets/pip.riv",
        ),
        PetRosterEntry(
            id = "clover",
            displayName = "Clover",
            species = "Bunny",
            defaultName = "Clover",
            personality = PetPersonality.CHEEKY,
            riveAssetPath = "pets/clover.riv",
        ),
    )

    private val messages = mapOf(
        PetMessageKey(PetEvent.PetTapped.key, PetEmotion.HAPPY, PetPersonality.CHEERY) to listOf(
            "Hi! Ready when you are.",
        ),
        PetMessageKey(PetEvent.PetLongPressed.key, PetEmotion.PROUD, PetPersonality.CALM) to listOf(
            "Thanks for checking in.",
        ),
    )

    private class MutableClock(
        private var currentInstant: Instant,
        private val zoneId: ZoneId = ZoneOffset.UTC,
    ) : Clock() {
        fun advanceSeconds(seconds: Long) {
            currentInstant = currentInstant.plusSeconds(seconds)
        }

        override fun getZone(): ZoneId = zoneId
        override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)
        override fun instant(): Instant = currentInstant
    }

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

    @Before
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        mutableClock = MutableClock(Instant.parse("2026-12-11T10:00:00Z"))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): PetRoomViewModel = PetRoomViewModel(
        preferencesRepository = preferencesRepository,
        petRoster = roster,
        petMoodEngine = PetMoodEngine(clock = mutableClock),
        petMessageEngine = PetMessageEngine(
            messagesByKey = messages,
            clock = mutableClock,
            random = Random(0),
        ),
    )

    @Test
    fun `selectPet updates selected pet and default name`() = runTest {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.selectPet("pip")
        val state = viewModel.uiState.first { it.selectedPet?.id == "pip" }
        assertEquals("Pip", state.petName)
        assertEquals(PetEmotion.HAPPY, state.emotion)
        assertEquals(PetReactionType.CELEBRATE, state.reactionSignal?.type)
        collectJob.cancel()
    }

    @Test
    fun `renamePet persists trimmed name and preserves it across pet switches`() = runTest {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.renamePet("  Bean  ")
        val renamed = viewModel.uiState.first { it.petName == "Bean" }
        assertEquals("Bean", renamed.petName)

        viewModel.selectPet("clover")
        val switched = viewModel.uiState.first { it.selectedPet?.id == "clover" }
        assertEquals("Bean", switched.petName)
        collectJob.cancel()
    }

    @Test
    fun `quietPet mutes bubble messages and tap reactions still animate`() = runTest {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.onPetTapped()
        val afterTap = viewModel.uiState.first { it.reactionSignal?.type == PetReactionType.TAP }
        assertNotNull(afterTap.bubbleMessage)

        viewModel.setQuietPet(true)
        val quietState = viewModel.uiState.first { it.quietPet }
        assertNull(quietState.bubbleMessage)

        mutableClock.advanceSeconds(120)
        viewModel.onPetTapped()
        assertTrue(viewModel.uiState.value.quietPet)
        assertNull(viewModel.uiState.value.bubbleMessage)
        assertEquals(PetReactionType.TAP, viewModel.uiState.value.reactionSignal?.type)
        collectJob.cancel()
    }
}
