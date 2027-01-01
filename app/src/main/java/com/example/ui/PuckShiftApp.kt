package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppTab
import com.example.model.GameUiModel
import com.example.ui.components.ExcitementBreakdownSheet
import com.example.ui.components.SpoilerVaultSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TeamScheduleScreen
import com.example.ui.theme.PuckShiftThemeTokens
import com.example.util.ExternalIntents
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(
        tab = AppTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard"
    ),
    NavDestination(
        tab = AppTab.TEAM_SCHEDULE,
        labelRes = R.string.nav_team_schedule,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_team_schedule"
    ),
    NavDestination(
        tab = AppTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun PuckShiftApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val noBrowserMsg = stringResource(R.string.error_no_browser)
    val noCalendarMsg = stringResource(R.string.error_no_calendar)
    val cacheClearedMsg = stringResource(R.string.settings_cache_cleared_msg)
    val vaultUnlockedMsg = stringResource(R.string.vault_unlocked_snackbar)
    val vaultOpenLabel = stringResource(R.string.vault_snackbar_open)

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openDazn: (GameUiModel) -> Unit = { game ->
        if (!ExternalIntents.openDaznReplay(context, game)) {
            showMessage(noBrowserMsg)
        }
    }

    val openYoutube: (GameUiModel) -> Unit = { game ->
        if (!ExternalIntents.openYoutubeHighlights(context, game)) {
            showMessage(noBrowserMsg)
        }
    }

    val openYoutubePressers: (GameUiModel) -> Unit = { game ->
        if (!ExternalIntents.openYoutubePressers(context, game)) {
            showMessage(noBrowserMsg)
        }
    }

    val openRedditThread: (GameUiModel) -> Unit = { game ->
        if (!ExternalIntents.openRedditPostGameThread(context, game)) {
            showMessage(noBrowserMsg)
        }
    }

    val handleToggleWatched: (GameUiModel) -> Unit = { game ->
        val nowWatched = viewModel.toggleWatched(game.id)
        if (nowWatched) {
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = vaultUnlockedMsg,
                    actionLabel = vaultOpenLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.openSpoilerVault(game)
                }
            }
        }
    }

    val scheduleLive: (GameUiModel) -> Unit = { game ->
        if (!ExternalIntents.scheduleWatchLive(context, game)) {
            showMessage(noCalendarMsg)
        }
    }

    val scheduleNextDay: (GameUiModel) -> Unit = { game ->
        val launched = ExternalIntents.scheduleWatchNextDay(
            context = context,
            game = game,
            watchHour = uiState.settings.nextDayWatchHour,
            watchMinute = uiState.settings.nextDayWatchMinute
        )
        if (!launched) {
            showMessage(noCalendarMsg)
        }
    }

    BackHandler(enabled = uiState.currentTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val colorScheme = MaterialTheme.colorScheme
        val extended = PuckShiftThemeTokens.extended

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colorScheme.outline
                        )
                        NavigationBar(
                            containerColor = extended.navBarBackground,
                            tonalElevation = 0.dp
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = uiState.currentTab == dest.tab
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colorScheme.primary,
                                        selectedTextColor = colorScheme.primary,
                                        indicatorColor = colorScheme.primaryContainer,
                                        unselectedIconColor = extended.navBarInactive,
                                        unselectedTextColor = extended.navBarInactive
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = extended.navBarBackground,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colorScheme.primary,
                                    selectedTextColor = colorScheme.primary,
                                    indicatorColor = colorScheme.primaryContainer,
                                    unselectedIconColor = extended.navBarInactive,
                                    unselectedTextColor = extended.navBarInactive
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (uiState.currentTab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onSelectWindow = viewModel::selectDashboardWindow,
                                onSelectTeamFilter = viewModel::selectDashboardTeamFilter,
                                onToggleMatineesFilter = viewModel::toggleDashboardMatineesOnly,
                                onRefresh = { viewModel.refreshDashboard(isPullRefresh = true) },
                                onRequestExcitementScore = viewModel::requestExcitementScore,
                                onOpenExcitementBreakdown = viewModel::openExcitementBreakdown,
                                onToggleWatched = handleToggleWatched,
                                onOpenSpoilerVault = viewModel::openSpoilerVault,
                                onOpenDazn = openDazn,
                                onOpenYoutube = openYoutube,
                                onScheduleWatchLive = scheduleLive,
                                onScheduleWatchNextDay = scheduleNextDay
                            )

                            AppTab.TEAM_SCHEDULE -> TeamScheduleScreen(
                                uiState = uiState,
                                onSelectFilter = viewModel::selectTeamScheduleFilter,
                                onRefresh = { viewModel.refreshTeamSchedule(isPullRefresh = true) },
                                onScheduleWatchLive = scheduleLive,
                                onScheduleWatchNextDay = scheduleNextDay
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onSelectFavoriteTeam = viewModel::updateFavoriteTeam,
                                onSelectWatchTime = viewModel::updateNextDayWatchTime,
                                onToggleShowExcitement = viewModel::updateShowExcitementScores,
                                onClearScoreCache = {
                                    viewModel.clearScoreCache()
                                    showMessage(cacheClearedMsg)
                                }
                            )
                        }
                    }
                }
            }
        }

        SpoilerVaultSheet(
            vaultState = uiState.spoilerVaultState,
            onDismiss = viewModel::closeSpoilerVault,
            onRetry = viewModel::openSpoilerVault,
            onOpenPressers = openYoutubePressers,
            onOpenReddit = openRedditThread
        )

        ExcitementBreakdownSheet(
            selection = uiState.selectedExcitementBreakdown,
            onDismiss = viewModel::closeExcitementBreakdown
        )
    }
}
