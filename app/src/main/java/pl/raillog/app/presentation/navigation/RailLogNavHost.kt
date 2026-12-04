package pl.raillog.app.presentation.navigation

import android.view.HapticFeedbackConstants
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import pl.raillog.app.core.designsystem.AppThemeMode
import pl.raillog.app.core.designsystem.RailLogMotion
import pl.raillog.app.core.designsystem.contentWidth
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.repository.PlanRepository
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.core.util.shouldShowOnboarding
import pl.raillog.app.presentation.onboarding.OnboardingScreen
import pl.raillog.app.presentation.about.AboutScreen
import pl.raillog.app.presentation.calendar.CalendarScreen
import pl.raillog.app.presentation.calendar.CalendarViewModel
import pl.raillog.app.presentation.dashboard.DashboardScreen
import pl.raillog.app.presentation.dashboard.DashboardViewModel
import pl.raillog.app.presentation.detail.DutyDetailScreen
import pl.raillog.app.presentation.detail.DutyDetailViewModel
import pl.raillog.app.presentation.dutyform.DutyFormScreen
import pl.raillog.app.presentation.dutyform.DutyFormViewModel
import pl.raillog.app.presentation.history.HistoryScreen
import pl.raillog.app.presentation.history.HistoryViewModel
import pl.raillog.app.presentation.settings.SettingsScreen
import pl.raillog.app.presentation.settings.SettingsViewModel
import pl.raillog.app.presentation.statistics.StatisticsScreen
import pl.raillog.app.presentation.statistics.StatisticsViewModel
import pl.raillog.app.presentation.yearreview.YearReviewScreen
import pl.raillog.app.presentation.yearreview.YearReviewViewModel
import pl.raillog.app.core.play.UpdatePrompt
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class BottomNavItem(val screen: Screen, val title: String, val icon: ImageVector) {
    object Start : BottomNavItem(Screen.Dashboard, "Start", Icons.Default.Home)
    object Duties : BottomNavItem(Screen.History, "Służby", Icons.Default.Train)
    object Stats : BottomNavItem(Screen.Statistics, "Statystyki", Icons.Default.BarChart)
    object Settings : BottomNavItem(Screen.Settings, "Ustawienia", Icons.Default.Settings)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RailLogNavHost(
    repository: DutyRepository,
    planRepository: PlanRepository,
    themeMode: AppThemeMode,
    appPreferences: AppPreferences? = null,
    deepLinkIntent: Intent? = null,
    onDeepLinkHandled: () -> Unit = {},
    onDutySaved: suspend (suspend () -> Int) -> Unit = {},
    updatePrompt: UpdatePrompt? = null,
    onUpdateAction: (UpdatePrompt) -> Unit = {},
    onThemeModeChanged: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val requestReminderRefresh = remember(context) {
        (context.applicationContext as? pl.raillog.app.RailLogApplication)?.let { app -> { app.requestReminderRefresh() } } ?: {}
    }
    val requestWidgetRefresh = remember(context) {
        (context.applicationContext as? pl.raillog.app.RailLogApplication)?.let { app -> { app.requestWidgetRefresh() } } ?: {}
    }
    val preferences = appPreferences ?: remember(context) { AppPreferences(context) }
    val distanceEnabled by preferences.distanceEnabledFlow.collectAsState()
    val amountsEnabled by preferences.kilometerAmountsEnabledFlow.collectAsState()
    val rateGrosz by preferences.kilometerRateGroszFlow.collectAsState()
    val normOverrides by preferences.workingTimeNormOverridesFlow.collectAsState()
    val currentMonthNorm = java.time.YearMonth.now()
    val currentMonthNormMinutes = pl.raillog.app.core.util.WorkingTimeNorm.resolveMinutes(
        currentMonthNorm, normOverrides[currentMonthNorm]
    )
    var onboardingVisible by remember { mutableStateOf<Boolean?>(null) }
    var pendingDestination by remember { mutableStateOf<String?>(null) }
    var focusPlanInSettings by remember { mutableStateOf(false) }
    LaunchedEffect(repository, preferences) {
        if (preferences.onboardingDone) {
            onboardingVisible = false
        } else {
            val hasDuties = repository.getAllDuties().first().isNotEmpty()
            if (hasDuties) preferences.onboardingDone = true
            onboardingVisible = shouldShowOnboarding(preferences.onboardingDone, hasDuties)
        }
    }
    if (onboardingVisible == null) return
    if (onboardingVisible == true) {
        OnboardingScreen(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().contentWidth(),
            onSkip = {
                preferences.onboardingDone = true
                onboardingVisible = false
            },
            onImportPlan = {
                preferences.onboardingDone = true
                focusPlanInSettings = true
                pendingDestination = Screen.Settings.route
                onboardingVisible = false
            },
            onCreateDuty = {
                preferences.onboardingDone = true
                pendingDestination = Screen.DutyForm.createRoute(0L)
                onboardingVisible = false
            }
        )
        return
    }

    val navController = rememberNavController()
    LaunchedEffect(deepLinkIntent) {
        deepLinkIntent?.let { intent ->
            val navigationIntent = Intent(intent).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            )
            navController.handleDeepLink(navigationIntent)
            onDeepLinkHandled()
        }
    }
    LaunchedEffect(pendingDestination) {
        pendingDestination?.let { destination ->
            navController.navigate(destination) { launchSingleTop = true }
            pendingDestination = null
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(updatePrompt) {
        val prompt = updatePrompt ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(prompt.message, actionLabel = prompt.action, withDismissAction = true, duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) onUpdateAction(prompt)
    }
    suspend fun showUndoSnackbar(duty: Duty) {
        val result = snackbarHostState.showSnackbar(
            message = "Usunięto służbę",
            actionLabel = "Cofnij",
            withDismissAction = true
        )
        if (result == SnackbarResult.ActionPerformed) {
            if (repository.restoreDuty(duty).isFailure) snackbarHostState.showSnackbar("Nie udało się cofnąć usunięcia")
            else requestWidgetRefresh()
        }
    }
    val slideOffsetPx = with(LocalDensity.current) { 30.dp.roundToPx() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        BottomNavItem.Start,
        BottomNavItem.Duties,
        BottomNavItem.Stats,
        BottomNavItem.Settings
    )

    val showBottomBar = currentRoute in listOf(
        Screen.Dashboard.route,
        Screen.History.route,
        Screen.Statistics.route,
        Screen.Settings.route
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    shadowElevation = if (isDark) 8.dp else 0.dp,
                    border = if (isDark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentRoute == item.screen.route
                            CompactNavItem(
                                item = item,
                                selected = selected,
                                isDark = isDark,
                                onClick = {
                                    if (currentRoute != item.screen.route) {
                                        navController.navigate(item.screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        SharedTransitionLayout {
        val sharedTransitionScope: SharedTransitionScope = this
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(paddingValues).contentWidth(),
            enterTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                when {
                    initialRoute.isDetailOrFormRoute() || targetRoute.isDetailOrFormRoute() -> sharedAxisEnterTransition(slideOffsetPx)
                    initialRoute.isBottomTabRoute() && targetRoute.isBottomTabRoute() -> bottomTabEnterTransition()
                    else -> fadeIn(tween(700))
                }
            },
            exitTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                when {
                    initialRoute.isDetailOrFormRoute() || targetRoute.isDetailOrFormRoute() -> sharedAxisExitTransition(-slideOffsetPx)
                    initialRoute.isBottomTabRoute() && targetRoute.isBottomTabRoute() -> bottomTabExitTransition()
                    else -> fadeOut(tween(700))
                }
            },
            popEnterTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                when {
                    initialRoute.isDetailOrFormRoute() || targetRoute.isDetailOrFormRoute() -> sharedAxisEnterTransition(-slideOffsetPx)
                    initialRoute.isBottomTabRoute() && targetRoute.isBottomTabRoute() -> bottomTabEnterTransition()
                    else -> fadeIn(tween(700))
                }
            },
            popExitTransition = {
                val initialRoute = initialState.destination.route
                val targetRoute = targetState.destination.route
                when {
                    initialRoute.isDetailOrFormRoute() || targetRoute.isDetailOrFormRoute() -> sharedAxisExitTransition(slideOffsetPx)
                    initialRoute.isBottomTabRoute() && targetRoute.isBottomTabRoute() -> bottomTabExitTransition()
                    else -> fadeOut(tween(700))
                }
            }
        ) {
            // Dashboard
            composable(Screen.Dashboard.route) {
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory(repository, planRepository))
                DashboardScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    amountsEnabled = amountsEnabled,
                    rateGrosz = rateGrosz,
                    normMinutes = currentMonthNormMinutes,
                    onNavigateToNewDuty = { prefilledVehicle ->
                        val route = if (prefilledVehicle != null) {
                            val encoded = URLEncoder.encode(prefilledVehicle, StandardCharsets.UTF_8.toString())
                            "duty_form?dutyId=0&prefilledVehicle=$encoded"
                        } else {
                            Screen.DutyForm.createRoute(0L)
                        }
                        navController.navigate(route)
                    },
                    onNavigateToDutyDetail = { dutyId ->
                        navController.navigate(Screen.DutyDetail.createRoute(dutyId))
                    },
                    onSaveFromPlan = { plannedId ->
                        navController.navigate("duty_form?dutyId=0&plannedId=$plannedId")
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // History
            composable(Screen.History.route) {
                val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(repository, requestWidgetRefresh))
                HistoryScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    amountsEnabled = amountsEnabled,
                    rateGrosz = rateGrosz,
                    onNavigateToDutyDetail = { dutyId ->
                        navController.navigate(Screen.DutyDetail.createRoute(dutyId))
                    },
                    onNavigateToCalendar = {
                        navController.navigate(Screen.Calendar.route)
                    },
                    onNavigateToNewDuty = { navController.navigate(Screen.DutyForm.createRoute(0L)) },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = this
                )
            }

            // Statistics
            composable(
                Screen.Statistics.route,
                deepLinks = listOf(navDeepLink { uriPattern = Screen.Statistics.deepLink })
            ) {
                val vm: StatisticsViewModel = viewModel(factory = StatisticsViewModel.Factory(repository, planRepository))
                StatisticsScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    amountsEnabled = amountsEnabled,
                    rateGrosz = rateGrosz,
                    reportRepository = repository,
                    reportPreferences = preferences,
                    onWorkingNormChanged = requestWidgetRefresh,
                    onNavigateToYearReview = {
                        navController.navigate(Screen.YearReview.createRoute())
                    }
                )
            }

            composable(
                route = Screen.YearReview.route,
                arguments = listOf(
                    navArgument("year") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val initialYear = entry.arguments?.getString("year")?.toIntOrNull()
                val vm: YearReviewViewModel = viewModel(
                    factory = YearReviewViewModel.Factory(repository, initialYear)
                )
                YearReviewScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Settings
            composable(Screen.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository, planRepository, preferences, context, requestReminderRefresh, requestWidgetRefresh))
                SettingsScreen(
                    viewModel = vm,
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                    focusPlanSection = focusPlanInSettings,
                    onPlanSectionFocused = { focusPlanInSettings = false }
                    , onNavigateToAbout = { navController.navigate(Screen.About.route) },
                    reportRepository = repository,
                    reportPreferences = preferences,
                    distanceEnabled = distanceEnabled
                )
            }

            composable(Screen.About.route) {
                AboutScreen(onNavigateBack = { navController.popBackStack() })
            }

            // Calendar
            composable(
                Screen.Calendar.route,
                deepLinks = listOf(navDeepLink { uriPattern = Screen.Calendar.deepLink })
            ) {
                val vm: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(repository, planRepository))
                CalendarScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    amountsEnabled = amountsEnabled,
                    rateGrosz = rateGrosz,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDutyDetail = { dutyId ->
                        navController.navigate(Screen.DutyDetail.createRoute(dutyId))
                    },
                    onSaveFromPlan = { plannedId ->
                        navController.navigate("duty_form?dutyId=0&plannedId=$plannedId")
                    },
                    onNavigateToNewDuty = { date ->
                        navController.navigate(Screen.DutyForm.createRoute(date = date.toString()))
                    }
                )
            }

            // Duty Form (New & Edit)
            composable(
                route = Screen.DutyForm.route,
                deepLinks = listOf(
                    navDeepLink { uriPattern = Screen.DutyForm.deepLink },
                    navDeepLink { uriPattern = Screen.DutyForm.deepLinkWithArguments }
                ),
                arguments = listOf(
                    navArgument("dutyId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("prefilledVehicle") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("plannedId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("duplicateId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) { backStackEntry ->
                val dutyId = backStackEntry.arguments?.getLong("dutyId") ?: 0L
                val plannedId = backStackEntry.arguments?.getLong("plannedId") ?: 0L
                val duplicateId = backStackEntry.arguments?.getLong("duplicateId") ?: 0L
                val rawPrefilled = backStackEntry.arguments?.getString("prefilledVehicle")
                val initialDate = backStackEntry.arguments?.getString("date")?.let { raw ->
                    runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
                }
                val prefilled = if (rawPrefilled != null) {
                    URLDecoder.decode(rawPrefilled, StandardCharsets.UTF_8.toString())
                } else null

                val vm: DutyFormViewModel = viewModel(
                    factory = DutyFormViewModel.factory(repository, planRepository, dutyId, prefilled, plannedId, initialDate, duplicateId, preferences) { requestReminderRefresh(); requestWidgetRefresh() }
                )

                DutyFormScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = {
                        navController.popBackStack()
                        scope.launch {
                            snackbarHostState.showSnackbar("Służba zapisana ✓")
                        }
                        scope.launch {
                            try { onDutySaved { repository.getAllDuties().first().size } }
                            catch (cancelled: CancellationException) { throw cancelled }
                            catch (error: Exception) {
                                android.util.Log.w("RailLog", "Nie udało się sprawdzić liczby służb dla oceny", error)
                            }
                        }
                    }
                )
            }

            // Detail
            composable(
                route = Screen.DutyDetail.route,
                arguments = listOf(
                    navArgument("dutyId") {
                        type = NavType.LongType
                    }
                )
            ) { backStackEntry ->
                val dutyId = backStackEntry.arguments?.getLong("dutyId") ?: 0L
                val vm: DutyDetailViewModel = viewModel(
                    factory = DutyDetailViewModel.Factory(repository, dutyId, requestWidgetRefresh)
                )

                DutyDetailScreen(
                    viewModel = vm,
                    distanceEnabled = distanceEnabled,
                    amountsEnabled = amountsEnabled,
                    rateGrosz = rateGrosz,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id ->
                        navController.navigate("duty_form?dutyId=$id&prefilledVehicle=")
                    },
                    onNavigateToDuplicate = { id ->
                        navController.navigate(Screen.DutyForm.createDuplicateRoute(id))
                    },
                    onDutyDeleted = { deletedDuty ->
                        val previousRoute = navController.previousBackStackEntry?.destination?.route
                        if (previousRoute == Screen.History.route) {
                            navController.popBackStack(Screen.History.route, inclusive = false)
                        } else {
                            navController.navigate(Screen.History.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        scope.launch { showUndoSnackbar(deletedDuty) }
                    },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = this
                )
            }
        }
        }
    }
}

private fun String?.isBottomTabRoute(): Boolean = when (this) {
    Screen.Dashboard.route, Screen.History.route, Screen.Statistics.route, Screen.Settings.route -> true
    else -> false
}

private fun String?.isDetailOrFormRoute(): Boolean =
    this?.startsWith("duty_form") == true || this?.startsWith("duty_detail/") == true

private fun sharedAxisEnterTransition(offsetPx: Int): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { offsetPx },
        animationSpec = tween(RailLogMotion.longDurationMillis, easing = RailLogMotion.emphasized)
    ) + fadeIn(tween(RailLogMotion.longDurationMillis, easing = RailLogMotion.emphasized))

private fun sharedAxisExitTransition(offsetPx: Int): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { offsetPx },
        animationSpec = tween(RailLogMotion.longDurationMillis, easing = RailLogMotion.emphasized)
    ) + fadeOut(tween(RailLogMotion.longDurationMillis, easing = RailLogMotion.emphasized))

private fun bottomTabEnterTransition(): EnterTransition =
    fadeIn(tween(RailLogMotion.shortDurationMillis, delayMillis = RailLogMotion.shortDurationMillis, easing = RailLogMotion.emphasized)) +
        scaleIn(initialScale = .96f, animationSpec = tween(RailLogMotion.shortDurationMillis, delayMillis = RailLogMotion.shortDurationMillis, easing = RailLogMotion.emphasized))

private fun bottomTabExitTransition(): ExitTransition =
    fadeOut(tween(RailLogMotion.shortDurationMillis, easing = RailLogMotion.emphasized))

@Composable
private fun CompactNavItem(
    item: BottomNavItem,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.Tab) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) {
                activeColor.copy(alpha = if (isDark) 0.16f else 0.12f)
            } else {
                Color.Transparent
            },
            modifier = Modifier.size(width = 48.dp, height = 32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = if (selected) activeColor else inactiveColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) activeColor else inactiveColor
        )
    }
}
