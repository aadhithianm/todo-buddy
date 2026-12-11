package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategoryRepositoryTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var repository: CategoryRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `supports unlimited categories and archive filtering`() = runTest {
        val ids = (1..50).map { index ->
            repository.createCategory(
                name = "Category $index",
                colorArgb = 0xFF00AAFF,
                iconKey = "folder",
                sortOrder = index,
            )
        }

        assertEquals(50, repository.observeAllCategories().first().size)
        assertEquals(50, repository.observeActiveCategories().first().size)

        repository.setArchived(ids.first(), archived = true)
        assertEquals(49, repository.observeActiveCategories().first().size)
        assertEquals(50, repository.observeAllCategories().first().size)

        val first = repository.getCategoryById(ids.first())!!
        repository.updateCategory(first.copy(name = "  Renamed  ", archived = false))
        assertEquals("Renamed", repository.getCategoryById(ids.first())?.name)
        assertEquals(50, repository.observeActiveCategories().first().size)
    }

    @Test
    fun `blank category name throws`() = runTest {
        val result = runCatching {
            repository.createCategory(name = "   ", colorArgb = 0xFF000000, iconKey = "tag")
        }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }
}
