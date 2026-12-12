package io.github.aadhithianm.taskbuddy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyTheme
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemeConfig
import io.github.aadhithianm.taskbuddy.core.designsystem.isSystemAnimatorDisabled
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.NewTaskInput
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.feature.focus.FocusRoute
import io.github.aadhithianm.taskbuddy.feature.focus.FocusViewModel
import io.github.aadhithianm.taskbuddy.feature.habits.HabitTrackerRoute
import io.github.aadhithianm.taskbuddy.feature.habits.HabitTrackerViewModel
import io.github.aadhithianm.taskbuddy.feature.home.HomeRoute
import io.github.aadhithianm.taskbuddy.feature.home.HomeViewModel
import io.github.aadhithianm.taskbuddy.feature.onboarding.OnboardingRoute
import io.github.aadhithianm.taskbuddy.feature.pet.PetRoomRoute
import io.github.aadhithianm.taskbuddy.feature.pet.PetRoomViewModel
import io.github.aadhithianm.taskbuddy.feature.rewards.RewardsRoute
import io.github.aadhithianm.taskbuddy.feature.rewards.RewardsViewModel
import io.github.aadhithianm.taskbuddy.feature.settings.SettingsNavCallbacks
import io.github.aadhithianm.taskbuddy.feature.settings.SettingsRoute
import io.github.aadhithianm.taskbuddy.feature.settings.SettingsViewModel
import io.github.aadhithianm.taskbuddy.feature.stats.StatsRoute
import io.github.aadhithianm.taskbuddy.feature.stats.StatsViewModel
import io.github.aadhithianm.taskbuddy.feature.tasks.CategoriesRoute
import io.github.aadhithianm.taskbuddy.feature.tasks.CategoriesViewModel
import io.github.aadhithianm.taskbuddy.feature.tasks.TaskDraft
import io.github.aadhithianm.taskbuddy.feature.tasks.TaskEditorCallbacks
import io.github.aadhithianm.taskbuddy.feature.tasks.TaskEditorSheet
import io.github.aadhithianm.taskbuddy.feature.tasks.TasksRoute
import io.github.aadhithianm.taskbuddy.feature.tasks.TasksViewModel
import io.github.aadhithianm.taskbuddy.feature.themes.ThemeRoute
import io.github.aadhithianm.taskbuddy.feature.themes.ThemeViewModel
import io.github.aadhithianm.taskbuddy.feature.themes.WallpaperBackdrop
import io.github.aadhithianm.taskbuddy.feature.timetable.TimetableRoute
import io.github.aadhithianm.taskbuddy.feature.timetable.TimetableViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val ROUTE_CATEGORIES = "categories"
private const val ROUTE_THEMES = "themes"
private const val ROUTE_REWARDS = "rewards"
private const val ROUTE_STATS = "stats"
private const val ROUTE_FOCUS = "focus"
private const val ROUTE_TIMETABLE = "timetable"

private enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(route = "home", labelRes = R.string.nav_home, icon = Icons.Rounded.Home),
    TASKS(route = "tasks", labelRes = R.string.nav_tasks, icon = Icons.Rounded.CheckCircle),
    PET(route = "pet", labelRes = R.string.nav_pet, icon = Icons.Rounded.Favorite),
    SETTINGS(route = "settings", labelRes = R.string.nav_settings, icon = Icons.Rounded.Settings),
}

private data class HomeEditorState(
    val isOpen: Boolean = false,
    val editingTask: Task? = null,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TaskBuddyApp).container
        lifecycleScope.launch(Dispatchers.IO) {
            container.ensureInitialWorkScheduled()
        }
        setContent {
            val prefsState by container.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = prefsState ?: UserPreferences()
            val darkTheme = when (prefs.darkMode) {
                DarkModePreference.SYSTEM -> isSystemInDarkTheme()
                DarkModePreference.LIGHT -> false
                DarkModePreference.DARK -> true
            }
            val reduceMotion = prefs.reduceMotion || isSystemAnimatorDisabled(LocalContext.current)
            TaskBuddyTheme(
                darkTheme = darkTheme,
                reduceMotion = reduceMotion,
                config = ThemeConfig(
                    seedColor = prefs.themeSeedColor,
                    dynamicColorEnabled = prefs.dynamicColorEnabled,
                    fontKey = prefs.fontKey,
                ),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperBackdrop(wallpaperPath = prefs.wallpaperUri)
                    when {
                        prefsState == null -> Unit
                        !prefs.onboardingCompleted -> OnboardingRoute(
                            petRoster = container.petRoster,
                            onComplete = { selectedPetId, petName ->
                                lifecycleScope.launch {
                                    container.preferencesRepository.update { current ->
                                        current.copy(
                                            selectedPetId = selectedPetId,
                                            petName = petName,
                                            onboardingCompleted = true,
                                        )
                                    }
                                }
                            },
                        )
                        else -> TaskBuddyShell(container = container)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskBuddyShell(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != ROUTE_CATEGORIES &&
        currentRoute != ROUTE_THEMES &&
        currentRoute != ROUTE_REWARDS &&
        currentRoute != ROUTE_STATS &&
        currentRoute != ROUTE_FOCUS &&
        currentRoute != ROUTE_TIMETABLE

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                TaskBuddyBottomBar(
                    navController = navController,
                    currentDestinationHierarchy = backStackEntry?.destination?.hierarchy,
                )
            }
        },
    ) { innerPadding ->
        TaskBuddyNavHost(
            navController = navController,
            container = container,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun TaskBuddyBottomBar(
    navController: NavHostController,
    currentDestinationHierarchy: Sequence<androidx.navigation.NavDestination>?,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        TopLevelDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            val selected = currentDestinationHierarchy?.any { it.route == destination.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier
                    .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
                    .semantics { contentDescription = label },
                icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                label = { Text(text = label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun TaskBuddyNavHost(
    navController: NavHostController,
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.HOME.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.HOME.route) {
            HomeDestination(
                container = container,
                onOpenRewards = { navController.navigate(ROUTE_REWARDS) },
            )
        }
        composable(TopLevelDestination.TASKS.route) {
            TasksDestination(
                container = container,
                onManageCategories = { navController.navigate(ROUTE_CATEGORIES) },
            )
        }
        composable(ROUTE_CATEGORIES) {
            val categoriesViewModel: CategoriesViewModel = viewModel(
                factory = CategoriesViewModel.factory(container),
            )
            CategoriesRoute(
                viewModel = categoriesViewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(TopLevelDestination.PET.route) {
            val petRoomViewModel: PetRoomViewModel = viewModel(
                factory = PetRoomViewModel.factory(container),
            )
            PetRoomRoute(viewModel = petRoomViewModel)
        }
        composable(TopLevelDestination.SETTINGS.route) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(container),
            )
            SettingsRoute(
                viewModel = settingsViewModel,
                navCallbacks = SettingsNavCallbacks(
                    onOpenThemes = { navController.navigate(ROUTE_THEMES) },
                    onOpenRewards = { navController.navigate(ROUTE_REWARDS) },
                    onOpenStats = { navController.navigate(ROUTE_STATS) },
                    onOpenFocus = { navController.navigate(ROUTE_FOCUS) },
                    onOpenTimetable = { navController.navigate(ROUTE_TIMETABLE) },
                ),
            )
        }
        secondaryNavRoutes(navController = navController, container = container)
    }
}

private fun androidx.navigation.NavGraphBuilder.secondaryNavRoutes(
    navController: NavHostController,
    container: AppContainer,
) {
    composable(ROUTE_REWARDS) {
        val rewardsViewModel: RewardsViewModel = viewModel(
            factory = RewardsViewModel.factory(container),
        )
        RewardsRoute(viewModel = rewardsViewModel, onBack = { navController.popBackStack() })
    }
    composable(ROUTE_STATS) {
        val statsViewModel: StatsViewModel = viewModel(
            factory = StatsViewModel.factory(container),
        )
        StatsRoute(viewModel = statsViewModel, onBack = { navController.popBackStack() })
    }
    composable(ROUTE_THEMES) {
        val context = LocalContext.current
        val themeViewModel: ThemeViewModel = viewModel(
            factory = ThemeViewModel.factory(container, context),
        )
        ThemeRoute(viewModel = themeViewModel, onBack = { navController.popBackStack() })
    }
    composable(ROUTE_FOCUS) {
        val focusViewModel: FocusViewModel = viewModel(
            factory = FocusViewModel.factory(container),
        )
        FocusRoute(viewModel = focusViewModel, onBack = { navController.popBackStack() })
    }
    composable(ROUTE_TIMETABLE) {
        val timetableViewModel: TimetableViewModel = viewModel(
            factory = TimetableViewModel.factory(container),
        )
        TimetableRoute(viewModel = timetableViewModel, onBack = { navController.popBackStack() })
    }
}

@Composable
private fun TasksDestination(
    container: AppContainer,
    onManageCategories: () -> Unit,
) {
    val tasksViewModel: TasksViewModel = viewModel(factory = TasksViewModel.factory(container))
    val habitTrackerViewModel: HabitTrackerViewModel = viewModel(
        factory = HabitTrackerViewModel.factory(container),
    )
    TasksRoute(
        viewModel = tasksViewModel,
        today = container.timeProvider.today(),
        onManageCategories = onManageCategories,
        habitsContent = { habitsModifier ->
            HabitTrackerRoute(
                viewModel = habitTrackerViewModel,
                modifier = habitsModifier,
            )
        },
    )
}

@Composable
private fun HomeDestination(
    container: AppContainer,
    onOpenRewards: () -> Unit,
) {
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    val categories by remember(container) { container.categoryRepository.observeActiveCategories() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var editorState by remember { mutableStateOf(HomeEditorState()) }

    HomeRoute(
        viewModel = homeViewModel,
        onTaskClick = { taskId ->
            coroutineScope.launch {
                val task = container.taskRepository.getTaskById(taskId)
                if (task != null) {
                    editorState = HomeEditorState(isOpen = true, editingTask = task)
                }
            }
        },
        onAddTaskClick = { editorState = HomeEditorState(isOpen = true, editingTask = null) },
        onRewardsClick = onOpenRewards,
    )

    if (editorState.isOpen) {
        HomeEditorModal(
            container = container,
            editingTask = editorState.editingTask,
            categories = categories,
            onDismiss = { editorState = HomeEditorState() },
        )
    }
}

@Composable
private fun HomeEditorModal(
    container: AppContainer,
    editingTask: Task?,
    categories: List<io.github.aadhithianm.taskbuddy.data.local.entity.Category>,
    onDismiss: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val subtasks by remember(editingTask?.id) {
        if (editingTask != null) {
            container.taskRepository.observeSubtasks(editingTask.id)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    TaskEditorSheet(
        initialTask = editingTask,
        categories = categories,
        today = container.timeProvider.today(),
        subtasks = subtasks,
        callbacks = TaskEditorCallbacks(
            onDismiss = onDismiss,
            onSave = { draft ->
                onDismiss()
                coroutineScope.launch { saveTaskFromHome(container, editingTask, draft) }
            },
            onDelete = { taskId ->
                onDismiss()
                coroutineScope.launch {
                    container.taskRepository.deleteTask(taskId)
                    container.reminderScheduler.cancelTaskReminder(taskId)
                    container.streakRepository.refreshTodayProgress()
                }
            },
            onAddSubtask = { step ->
                editingTask?.let { task ->
                    coroutineScope.launch { container.taskRepository.addSubtask(task.id, step) }
                }
            },
            onToggleSubtask = { subtaskId ->
                coroutineScope.launch { container.taskRepository.toggleSubtask(subtaskId) }
            },
            onDeleteSubtask = { subtaskId ->
                coroutineScope.launch { container.taskRepository.deleteSubtask(subtaskId) }
            },
        ),
    )
}

private suspend fun saveTaskFromHome(
    container: AppContainer,
    existing: Task?,
    draft: TaskDraft,
) {
    val trimmedTitle = draft.title.trim()
    if (trimmedTitle.isEmpty()) return
    if (existing == null) {
        val createdId = container.taskRepository.createTask(
            NewTaskInput(
                title = trimmedTitle,
                notes = draft.notes.trim(),
                categoryId = draft.categoryId,
                priority = draft.priority,
                dueDate = draft.dueDate,
                dueTime = draft.dueTime,
                repeatRule = draft.repeatRule.toStorageValue(),
            ),
        )
        draft.pendingSubtasks.forEach { step ->
            if (step.isNotBlank()) {
                container.taskRepository.addSubtask(createdId, step)
            }
        }
        container.taskRepository.getTaskById(createdId)?.let { created ->
            container.reminderScheduler.scheduleTaskReminder(created)
        }
    } else {
        val updated = existing.copy(
            title = trimmedTitle,
            notes = draft.notes.trim(),
            categoryId = draft.categoryId,
            priority = draft.priority,
            dueDate = draft.dueDate,
            dueTime = draft.dueTime,
            repeatRule = draft.repeatRule.toStorageValue(),
        )
        container.taskRepository.updateTask(updated)
        container.reminderScheduler.scheduleTaskReminder(updated)
    }
    container.streakRepository.refreshTodayProgress()
}
