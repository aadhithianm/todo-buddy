package io.github.aadhithianm.taskbuddy.data.repository

import io.github.aadhithianm.taskbuddy.data.local.dao.CategoryDao
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import kotlinx.coroutines.flow.Flow

class CategoryRepository(
    private val categoryDao: CategoryDao,
) {
    fun observeAllCategories(): Flow<List<Category>> = categoryDao.observeAll()

    fun observeActiveCategories(): Flow<List<Category>> = categoryDao.observeActive()

    suspend fun getCategoryById(id: Long): Category? = categoryDao.getById(id)

    suspend fun createCategory(
        name: String,
        colorArgb: Long,
        iconKey: String,
        sortOrder: Int = 0,
    ): Long {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Category name must not be blank" }
        return categoryDao.insert(
            Category(
                name = trimmedName,
                colorArgb = colorArgb,
                iconKey = iconKey,
                sortOrder = sortOrder,
                archived = false,
            ),
        )
    }

    suspend fun updateCategory(category: Category) {
        val trimmedName = category.name.trim()
        require(trimmedName.isNotEmpty()) { "Category name must not be blank" }
        categoryDao.update(category.copy(name = trimmedName))
    }

    suspend fun setArchived(id: Long, archived: Boolean) {
        categoryDao.setArchived(id = id, archived = archived)
    }

    suspend fun deleteCategory(category: Category) {
        categoryDao.delete(category)
    }
}
