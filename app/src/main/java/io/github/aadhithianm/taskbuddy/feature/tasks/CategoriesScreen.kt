package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateAction
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults
import io.github.aadhithianm.taskbuddy.data.local.entity.Category

private val CategoryGridMinWidth = 156.dp
private val CategoryIconBadgeSize = 40.dp
private const val CONTAINER_ALPHA = 0.16f

@Immutable
data class CategoriesScreenActions(
    val onBack: () -> Unit,
    val onAddCategory: () -> Unit,
    val onEditCategory: (Category) -> Unit,
    val onArchiveCategory: (Long) -> Unit,
    val onUnarchiveCategory: (Long) -> Unit,
)

@Composable
fun CategoriesRoute(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        CategoriesScreenActions(
            onBack = onBack,
            onAddCategory = viewModel::openNewCategoryEditor,
            onEditCategory = viewModel::openEditCategoryEditor,
            onArchiveCategory = viewModel::archiveCategory,
            onUnarchiveCategory = viewModel::unarchiveCategory,
        )
    }

    CategoriesScreen(uiState = uiState, actions = actions, modifier = modifier)

    if (uiState.isEditorOpen) {
        CategoryEditorSheet(
            initialCategory = uiState.editingCategory,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::saveCategory,
        )
    }
}

@Composable
fun CategoriesScreen(
    uiState: CategoriesUiState,
    actions: CategoriesScreenActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CategoriesTopBar(onBack = actions.onBack) },
        floatingActionButton = { AddCategoryFab(onClick = actions.onAddCategory) },
    ) { innerPadding ->
        if (uiState.activeCategories.isEmpty() && uiState.archivedCategories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(TaskBuddySpacing.Lg),
            ) {
                EmptyStateCard(
                    title = stringResource(R.string.categories_empty_title),
                    message = stringResource(R.string.categories_empty_message),
                    action = EmptyStateAction(
                        label = stringResource(R.string.categories_add_button),
                        onClick = actions.onAddCategory,
                    ),
                )
            }
        } else {
            CategoriesGridContent(
                uiState = uiState,
                actions = actions,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoriesTopBar(onBack: () -> Unit) {
    val backA11y = stringResource(R.string.a11y_navigate_back)
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.categories_screen_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(TaskBuddySpacing.TouchTargetMin)
                    .semantics { contentDescription = backA11y },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backA11y,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun AddCategoryFab(onClick: () -> Unit) {
    val addCategoryA11y = stringResource(R.string.categories_add_button)
    FloatingActionButton(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.semantics { contentDescription = addCategoryA11y },
    ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = addCategoryA11y)
    }
}

@Composable
private fun CategoriesGridContent(
    uiState: CategoriesUiState,
    actions: CategoriesScreenActions,
    modifier: Modifier = Modifier,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = CategoryGridMinWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = TaskBuddySpacing.Lg,
            end = TaskBuddySpacing.Lg,
            top = TaskBuddySpacing.Sm,
            bottom = TaskBuddySpacing.Xxxl + TaskBuddySpacing.Xl,
        ),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalItemSpacing = TaskBuddySpacing.Md,
    ) {
        items(items = uiState.activeCategories, key = { it.id }) { category ->
            CategoryGridCard(
                category = category,
                archived = false,
                onEdit = { actions.onEditCategory(category) },
                onToggleArchive = { actions.onArchiveCategory(category.id) },
            )
        }

        if (uiState.archivedCategories.isNotEmpty()) {
            item(key = "archived_header", span = StaggeredGridItemSpan.FullLine) {
                Text(
                    text = stringResource(R.string.categories_archived_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = TaskBuddySpacing.Md),
                )
            }
            items(items = uiState.archivedCategories, key = { "archived_${it.id}" }) { category ->
                CategoryGridCard(
                    category = category,
                    archived = true,
                    onEdit = { actions.onEditCategory(category) },
                    onToggleArchive = { actions.onUnarchiveCategory(category.id) },
                )
            }
        }
    }
}

@Composable
private fun CategoryGridCard(
    category: Category,
    archived: Boolean,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
) {
    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(
            containerColor = if (archived) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        onClick = onEdit,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            CategoryCardHeader(category = category)
            CategoryCardActions(
                categoryName = category.name,
                archived = archived,
                onEdit = onEdit,
                onToggleArchive = onToggleArchive,
            )
        }
    }
}

@Composable
private fun CategoryCardHeader(category: Category) {
    val accentColor = Color(category.colorArgb)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        Box(
            modifier = Modifier
                .size(CategoryIconBadgeSize)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = CONTAINER_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CategoryIcons.iconForKey(category.iconKey),
                contentDescription = null,
                tint = accentColor,
            )
        }
        Text(
            text = category.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CategoryCardActions(
    categoryName: String,
    archived: Boolean,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
) {
    val editA11y = stringResource(R.string.a11y_edit_category, categoryName)
    val archiveA11y = stringResource(
        if (archived) R.string.a11y_unarchive_category else R.string.a11y_archive_category,
        categoryName,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onEdit,
            modifier = Modifier
                .size(TaskBuddySpacing.TouchTargetMin)
                .semantics { contentDescription = editA11y },
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = editA11y,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (archived) {
            IconButton(
                onClick = onToggleArchive,
                modifier = Modifier
                    .size(TaskBuddySpacing.TouchTargetMin)
                    .semantics { contentDescription = archiveA11y },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = archiveA11y,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            TextButton(
                onClick = onToggleArchive,
                modifier = Modifier
                    .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
                    .semantics { contentDescription = archiveA11y },
            ) {
                Text(
                    text = stringResource(R.string.categories_archive_action),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
