package io.github.aadhithianm.taskbuddy.feature.tasks

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoriesViewModelTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var categoryRepository: CategoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryRepository = CategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private suspend fun awaitState(
        viewModel: CategoriesViewModel,
        predicate: (CategoriesUiState) -> Boolean,
    ): CategoriesUiState = withTimeout(TIMEOUT_MS) {
        viewModel.uiState.first(predicate)
    }

    @Test
    fun `creates edits archives and restores categories`() = runBlocking {
        val viewModel = CategoriesViewModel(categoryRepository)
        val collectJob = launch { viewModel.uiState.collect {} }

        viewModel.openNewCategoryEditor()
        val opened = awaitState(viewModel) { it.isEditorOpen }
        assertTrue(opened.isEditorOpen)

        viewModel.saveCategory(
            name = "  Lectures  ",
            colorArgb = 0xFF6B5CE7L,
            iconKey = "star",
        )
        val afterCreate = awaitState(viewModel) {
            !it.isEditorOpen && it.activeCategories.size == 1
        }
        assertFalse(afterCreate.isEditorOpen)
        val created = afterCreate.activeCategories.single()
        assertEquals("Lectures", created.name)
        assertEquals("star", created.iconKey)

        viewModel.openEditCategoryEditor(created)
        viewModel.saveCategory(
            name = "Seminars",
            colorArgb = 0xFFF4A261L,
            iconKey = "calendar",
        )
        val afterUpdate = awaitState(viewModel) {
            it.activeCategories.singleOrNull()?.name == "Seminars"
        }
        val updated = afterUpdate.activeCategories.single()
        assertEquals(0xFFF4A261L, updated.colorArgb)
        assertEquals("calendar", updated.iconKey)

        viewModel.archiveCategory(updated.id)
        val afterArchive = awaitState(viewModel) {
            it.activeCategories.isEmpty() && it.archivedCategories.size == 1
        }
        assertTrue(afterArchive.activeCategories.isEmpty())
        assertEquals(1, afterArchive.archivedCategories.size)

        viewModel.unarchiveCategory(updated.id)
        val afterRestore = awaitState(viewModel) {
            it.activeCategories.size == 1 && it.archivedCategories.isEmpty()
        }
        assertEquals(1, afterRestore.activeCategories.size)
        assertTrue(afterRestore.archivedCategories.isEmpty())

        collectJob.cancel()
    }

    companion object {
        private const val TIMEOUT_MS = 10_000L
    }
}
