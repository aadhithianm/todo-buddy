package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

object CategoryIcons {
    val options: List<CategoryIconOption> = listOf(
        CategoryIconOption(key = "star", label = "Star", icon = Icons.Rounded.Star),
        CategoryIconOption(key = "heart", label = "Self-care", icon = Icons.Rounded.Favorite),
        CategoryIconOption(key = "home", label = "Home", icon = Icons.Rounded.Home),
        CategoryIconOption(key = "cart", label = "Shopping", icon = Icons.Rounded.ShoppingCart),
        CategoryIconOption(key = "calendar", label = "Schedule", icon = Icons.Rounded.DateRange),
        CategoryIconOption(key = "bell", label = "Reminders", icon = Icons.Rounded.Notifications),
        CategoryIconOption(key = "build", label = "Projects", icon = Icons.Rounded.Build),
        CategoryIconOption(key = "place", label = "Errands", icon = Icons.Rounded.Place),
        CategoryIconOption(key = "face", label = "Personal", icon = Icons.Rounded.Face),
        CategoryIconOption(key = "check", label = "Goals", icon = Icons.Rounded.CheckCircle),
    )

    private val byKey: Map<String, CategoryIconOption> = options.associateBy { it.key }

    fun iconForKey(key: String): ImageVector = byKey[key]?.icon ?: Icons.Rounded.Star

    fun labelForKey(key: String): String = byKey[key]?.label ?: "Star"
}
