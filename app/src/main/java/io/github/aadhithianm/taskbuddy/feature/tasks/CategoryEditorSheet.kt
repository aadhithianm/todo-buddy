package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.data.local.entity.Category

private val ColorSwatchOuterSize = 48.dp
private val ColorSwatchInnerSize = 36.dp
private const val COLOR_MASK_ARGB = 0xFFFFFFFFL
private const val SELECTED_CONTAINER_ALPHA = 0.16f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditorSheet(
    initialCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (name: String, colorArgb: Long, iconKey: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = TaskBuddyRadius.Large,
            topEnd = TaskBuddyRadius.Large,
        ),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        CategoryEditorSheetContent(
            initialCategory = initialCategory,
            onDismiss = onDismiss,
            onSave = onSave,
        )
    }
}

@Composable
private fun CategoryEditorSheetContent(
    initialCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (name: String, colorArgb: Long, iconKey: String) -> Unit,
) {
    val palette = TaskBuddyThemeTokens.colors.categoryPalette
    val defaultColorArgb = (palette.firstOrNull()?.toArgb()?.toLong() ?: 0L) and COLOR_MASK_ARGB
    var name by rememberSaveable(initialCategory?.id) { mutableStateOf(initialCategory?.name.orEmpty()) }
    var selectedColorArgb by rememberSaveable(initialCategory?.id) {
        mutableLongStateOf(initialCategory?.colorArgb ?: defaultColorArgb)
    }
    var selectedIconKey by rememberSaveable(initialCategory?.id) {
        mutableStateOf(initialCategory?.iconKey ?: CategoryIcons.options.first().key)
    }
    var showNameError by rememberSaveable(initialCategory?.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TaskBuddySpacing.Xl)
            .padding(bottom = TaskBuddySpacing.Xl)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Lg),
    ) {
        Text(
            text = stringResource(
                if (initialCategory == null) {
                    R.string.categories_editor_new_title
                } else {
                    R.string.categories_editor_edit_title
                },
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        CategoryNameField(
            name = name,
            showError = showNameError,
            onNameChange = {
                name = it
                if (showNameError && it.isNotBlank()) showNameError = false
            },
        )
        CategoryColorPicker(
            palette = palette,
            selectedColorArgb = selectedColorArgb,
            onSelectColor = { selectedColorArgb = it },
        )
        CategoryIconPicker(
            selectedIconKey = selectedIconKey,
            selectedColorArgb = selectedColorArgb,
            onSelectIcon = { selectedIconKey = it },
        )
        CategoryEditorActions(
            onDismiss = onDismiss,
            onSave = {
                if (name.isBlank()) showNameError = true else onSave(name, selectedColorArgb, selectedIconKey)
            },
        )
    }
}

@Composable
private fun CategoryNameField(
    name: String,
    showError: Boolean,
    onNameChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.categories_field_name_label)) },
        placeholder = { Text(stringResource(R.string.categories_field_name_placeholder)) },
        isError = showError,
        supportingText = if (showError) {
            { Text(stringResource(R.string.categories_field_name_error)) }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryColorPicker(
    palette: List<Color>,
    selectedColorArgb: Long,
    onSelectColor: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.categories_section_color),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            palette.forEachIndexed { index, swatchColor ->
                val swatchArgb = swatchColor.toArgb().toLong() and COLOR_MASK_ARGB
                ColorSwatchItem(
                    swatchColor = swatchColor,
                    isSelected = selectedColorArgb == swatchArgb,
                    contentDescription = stringResource(R.string.a11y_select_color, index + 1),
                    onClick = { onSelectColor(swatchArgb) },
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchItem(
    swatchColor: Color,
    isSelected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(ColorSwatchOuterSize)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(ColorSwatchInnerSize)
                .clip(CircleShape)
                .background(swatchColor)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryIconPicker(
    selectedIconKey: String,
    selectedColorArgb: Long,
    onSelectIcon: (String) -> Unit,
) {
    val selectedColor = Color(selectedColorArgb)
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.categories_section_icon),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            CategoryIcons.options.forEach { option ->
                val isSelected = selectedIconKey == option.key
                val iconA11y = stringResource(R.string.a11y_select_icon, option.label)
                Surface(
                    onClick = { onSelectIcon(option.key) },
                    modifier = Modifier
                        .size(TaskBuddySpacing.TouchTargetMin)
                        .semantics { contentDescription = iconA11y },
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    color = if (isSelected) {
                        selectedColor.copy(alpha = SELECTED_CONTAINER_ALPHA)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (isSelected) BorderStroke(1.dp, selectedColor) else null,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryEditorActions(
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) {
            Text(stringResource(R.string.editor_cancel))
        }
        Spacer(modifier = Modifier.size(TaskBuddySpacing.Sm))
        Button(
            onClick = onSave,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            shape = RoundedCornerShape(TaskBuddyRadius.Small),
        ) {
            Text(stringResource(R.string.editor_save))
        }
    }
}
