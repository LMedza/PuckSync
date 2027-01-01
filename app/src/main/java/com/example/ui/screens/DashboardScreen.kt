@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DashboardTeamFilter
import com.example.model.DashboardWindow
import com.example.model.ExcitementResult
import com.example.model.ExcitementState
import com.example.model.GameStatus
import com.example.model.GameUiModel
import com.example.model.UK_ZONE_ID
import com.example.ui.components.ArenaHeroHeader
import com.example.ui.components.DaySectionHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.ExcitementBadge
import com.example.ui.components.LiveMatineeBadge
import com.example.ui.components.SpecialEventBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamMonogramBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PuckShiftThemeTokens
import com.example.viewmodel.PuckShiftUiState
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ukTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm z", Locale.UK)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: PuckShiftUiState,
    onSelectWindow: (DashboardWindow) -> Unit,
    onSelectTeamFilter: (DashboardTeamFilter) -> Unit,
    onToggleMatineesFilter: () -> Unit,
    onRefresh: () -> Unit,
    onRequestExcitementScore: (Long) -> Unit,
    onOpenExcitementBreakdown: (GameUiModel, ExcitementResult) -> Unit,
    onToggleWatched: (GameUiModel) -> Unit,
    onOpenSpoilerVault: (GameUiModel) -> Unit,
    onOpenDazn: (GameUiModel) -> Unit,
    onOpenYoutube: (GameUiModel) -> Unit,
    onScheduleWatchLive: (GameUiModel) -> Unit,
    onScheduleWatchNextDay: (GameUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val groups = uiState.dashboardGroups
    val favAbbrev = uiState.settings.favoriteTeamAbbrev

    PullToRefreshBox(
        isRefreshing = uiState.isDashboardRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_game_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero_header") {
                ArenaHeroHeader(
                    title = stringResource(R.string.app_name),
                    subtitle = "21-Day Rolling Slate · ${stringResource(R.string.uk_time_zone_label)}",
                    onRefresh = onRefresh,
                    isRefreshing = uiState.isDashboardRefreshing
                )
            }

            item(key = "window_toggle") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = uiState.dashboardWindow == DashboardWindow.LAST_7_DAYS,
                        onClick = { onSelectWindow(DashboardWindow.LAST_7_DAYS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colorScheme.primaryContainer,
                            activeContentColor = colorScheme.onPrimaryContainer,
                            inactiveContainerColor = colorScheme.surface,
                            inactiveContentColor = colorScheme.onSurfaceVariant,
                            activeBorderColor = colorScheme.primary.copy(alpha = 0.55f),
                            inactiveBorderColor = PuckShiftThemeTokens.extended.cardBorder
                        ),
                        modifier = Modifier.testTag("segment_last_7_days")
                    ) {
                        Text(
                            text = stringResource(R.string.tab_last_7_days),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    SegmentedButton(
                        selected = uiState.dashboardWindow == DashboardWindow.NEXT_7_DAYS,
                        onClick = { onSelectWindow(DashboardWindow.NEXT_7_DAYS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colorScheme.primaryContainer,
                            activeContentColor = colorScheme.onPrimaryContainer,
                            inactiveContainerColor = colorScheme.surface,
                            inactiveContentColor = colorScheme.onSurfaceVariant,
                            activeBorderColor = colorScheme.primary.copy(alpha = 0.55f),
                            inactiveBorderColor = PuckShiftThemeTokens.extended.cardBorder
                        ),
                        modifier = Modifier.testTag("segment_next_7_days")
                    ) {
                        Text(
                            text = stringResource(R.string.tab_next_7_days),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            item(key = "team_filter_chips") {
                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorScheme.primaryContainer,
                    selectedLabelColor = colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = colorScheme.onPrimaryContainer,
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurfaceVariant,
                    iconColor = colorScheme.onSurfaceVariant
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "chip_all") {
                        val isAllSelected = uiState.dashboardTeamFilter == DashboardTeamFilter.ALL_GAMES
                        FilterChip(
                            selected = isAllSelected,
                            onClick = { onSelectTeamFilter(DashboardTeamFilter.ALL_GAMES) },
                            label = { Text(stringResource(R.string.filter_all_games)) },
                            leadingIcon = if (isAllSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isAllSelected,
                                borderColor = colorScheme.outline,
                                selectedBorderColor = colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.testTag("chip_all_games")
                        )
                    }

                    item(key = "chip_my_team") {
                        val isMyTeamSelected = uiState.dashboardTeamFilter == DashboardTeamFilter.MY_TEAM_ONLY
                        FilterChip(
                            selected = isMyTeamSelected,
                            onClick = { onSelectTeamFilter(DashboardTeamFilter.MY_TEAM_ONLY) },
                            label = { Text("${stringResource(R.string.filter_my_team_only)} ($favAbbrev)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isMyTeamSelected,
                                borderColor = colorScheme.outline,
                                selectedBorderColor = colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.testTag("chip_my_team_only")
                        )
                    }

                    if (uiState.dashboardWindow == DashboardWindow.NEXT_7_DAYS) {
                        item(key = "chip_matinees") {
                            FilterChip(
                                selected = uiState.dashboardMatineesOnly,
                                onClick = onToggleMatineesFilter,
                                label = { Text(stringResource(R.string.filter_matinees)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (uiState.dashboardMatineesOnly) {
                                            Icons.Rounded.Check
                                        } else {
                                            Icons.Rounded.WbSunny
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = uiState.dashboardMatineesOnly,
                                    borderColor = colorScheme.outline,
                                    selectedBorderColor = colorScheme.primary,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp
                                ),
                                modifier = Modifier.testTag("chip_dashboard_matinees")
                            )
                        }
                    }
                }
            }

            when {
                uiState.isDashboardLoading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = colorScheme.primary)
                                Text(
                                    text = "Fetching spoiler-free NHL slate…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                uiState.dashboardError != null && uiState.rollingGames.isEmpty() -> {
                    item(key = "error") {
                        ErrorStatePanel(
                            title = stringResource(R.string.error_network_title),
                            body = stringResource(R.string.error_network_body),
                            onRetry = onRefresh
                        )
                    }
                }

                groups.isEmpty() -> {
                    item(key = "empty") {
                        val isLast7 = uiState.dashboardWindow == DashboardWindow.LAST_7_DAYS
                        val isMatineesFiltered = !isLast7 && uiState.dashboardMatineesOnly
                        EmptyStatePanel(
                            title = stringResource(
                                when {
                                    isLast7 -> R.string.empty_last_7_days_title
                                    isMatineesFiltered -> R.string.empty_next_14_days_matinees_title
                                    else -> R.string.empty_next_7_days_title
                                }
                            ),
                            body = stringResource(
                                when {
                                    isLast7 -> R.string.empty_last_7_days_body
                                    isMatineesFiltered -> R.string.empty_next_14_days_matinees_body
                                    else -> R.string.empty_next_7_days_body
                                }
                            )
                        )
                    }
                }

                else -> {
                    groups.forEach { group ->
                        item(key = "day_header_${group.date}") {
                            DaySectionHeader(
                                date = group.date,
                                gameCount = group.games.size
                            )
                        }
                        items(
                            items = group.games,
                            key = { "game_${it.id}" }
                        ) { game ->
                            val isFavorite = game.involvesTeam(favAbbrev)
                            if (game.status == GameStatus.REPLAY_READY) {
                                CompletedGameCard(
                                    game = game,
                                    favoriteTeamAbbrev = favAbbrev,
                                    isFavoriteTeamGame = isFavorite,
                                    isWatched = uiState.watchedGameIds.contains(game.id),
                                    showExcitementScores = uiState.settings.showExcitementScores,
                                    excitementState = uiState.excitementByGameId[game.id]
                                        ?: ExcitementState.Idle,
                                    onRequestExcitementScore = { onRequestExcitementScore(game.id) },
                                    onOpenExcitementBreakdown = { result ->
                                        onOpenExcitementBreakdown(game, result)
                                    },
                                    onToggleWatched = { onToggleWatched(game) },
                                    onOpenSpoilerVault = { onOpenSpoilerVault(game) },
                                    onOpenDazn = { onOpenDazn(game) },
                                    onOpenYoutube = { onOpenYoutube(game) }
                                )
                            } else {
                                UpcomingDashboardGameCard(
                                    game = game,
                                    favoriteTeamAbbrev = favAbbrev,
                                    isFavoriteTeamGame = isFavorite,
                                    onScheduleWatchLive = { onScheduleWatchLive(game) },
                                    onScheduleWatchNextDay = { onScheduleWatchNextDay(game) }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CompletedGameCard(
    game: GameUiModel,
    favoriteTeamAbbrev: String,
    isFavoriteTeamGame: Boolean,
    isWatched: Boolean,
    showExcitementScores: Boolean,
    excitementState: ExcitementState,
    onRequestExcitementScore: () -> Unit,
    onOpenExcitementBreakdown: (ExcitementResult) -> Unit,
    onToggleWatched: () -> Unit,
    onOpenSpoilerVault: () -> Unit,
    onOpenDazn: () -> Unit,
    onOpenYoutube: () -> Unit
) {
    LaunchedEffect(game.id, showExcitementScores, excitementState) {
        if (showExcitementScores && excitementState is ExcitementState.Idle) {
            onRequestExcitementScore()
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val contentAlpha by animateFloatAsState(
        targetValue = if (isWatched) 0.65f else 1f,
        label = "watched_card_alpha"
    )
    val containerColor by animateColorAsState(
        targetValue = colorScheme.surface,
        label = "completed_card_bg"
    )
    val borderColor = colorScheme.outline
    val ukStartLabel = game.startTimeUtc.atZone(UK_ZONE_ID).format(ukTimeFormatter)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_game_card_${game.id}"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // Top Meta Row: Status, Favorite/SpecialEvent/GameType tags, Watched toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = stringResource(R.string.status_replay_ready),
                        accentColor = colorScheme.onSurface,
                        containerColor = colorScheme.surfaceVariant
                    )
                    if (isFavoriteTeamGame) {
                        StatusPill(
                            text = stringResource(R.string.badge_my_team),
                            accentColor = extended.ochreAccent,
                            containerColor = extended.ochreContainer,
                            icon = Icons.Rounded.Star
                        )
                    }
                    game.specialEventLabel?.let { eventLabel ->
                        SpecialEventBadge(
                            label = eventLabel,
                            modifier = Modifier.testTag("special_event_pill_${game.id}")
                        )
                    }
                    if (game.gameType == 3) {
                        StatusPill(
                            text = stringResource(R.string.badge_playoffs),
                            accentColor = extended.ochreAccent,
                            containerColor = extended.ochreContainer
                        )
                    }
                }

                IconButton(
                    onClick = onToggleWatched,
                    modifier = Modifier.testTag("watched_toggle_${game.id}")
                ) {
                    Icon(
                        imageVector = if (isWatched) Icons.Rounded.CheckCircle
                        else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = stringResource(
                            if (isWatched) R.string.action_mark_unwatched
                            else R.string.action_mark_watched
                        ),
                        tint = if (isWatched) colorScheme.secondary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Matchup Row — strictly Away Team @ Home Team (zero score slots)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeamMonogramBadge(
                    abbrev = game.awayTeam.abbrev,
                    isFavorite = game.awayTeam.abbrev.equals(favoriteTeamAbbrev, ignoreCase = true)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${game.awayTeam.fullName} @ ${game.homeTeam.fullName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Puck drop · $ukStartLabel${if (isWatched) " · ${stringResource(R.string.action_watched_label)}" else ""}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                TeamMonogramBadge(
                    abbrev = game.homeTeam.abbrev,
                    isFavorite = game.homeTeam.abbrev.equals(favoriteTeamAbbrev, ignoreCase = true)
                )
            }

            // Blind Excitement Score Row (Spoiler-Free)
            if (showExcitementScores) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.worth_watching_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    ExcitementBadge(
                        state = excitementState,
                        isFavoriteTeamGame = isFavoriteTeamGame,
                        onClick = (excitementState as? ExcitementState.Ready)?.let { ready ->
                            { onOpenExcitementBreakdown(ready.result) }
                        },
                        modifier = Modifier.testTag("excitement_badge_${game.id}")
                    )
                }
            }

            // Replay Action Buttons: Solid warm ochre DAZN CTA & Outlined YouTube button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenDazn,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dazn_button_${game.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_dazn_replay),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenYoutube,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("youtube_button_${game.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colorScheme.surfaceVariant,
                        contentColor = colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = null,
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_youtube_highlights),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
            }

            // Spoiler Vault Footer: strictly locked until marked Watched
            HorizontalDivider(color = colorScheme.outline)
            AnimatedContent(
                targetState = isWatched,
                label = "vault_footer_transition"
            ) { watched ->
                if (!watched) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("vault_locked_footer_${game.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.vault_locked_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onOpenSpoilerVault,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_vault_button_${game.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(1.dp, colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.vault_open_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingDashboardGameCard(
    game: GameUiModel,
    favoriteTeamAbbrev: String,
    isFavoriteTeamGame: Boolean,
    onScheduleWatchLive: () -> Unit,
    onScheduleWatchNextDay: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val ukStartLabel = game.startTimeUtc.atZone(UK_ZONE_ID).format(ukTimeFormatter)
    val isInProgress = game.status == GameStatus.IN_PROGRESS

    val isMatinee = game.isMatinee

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upcoming_game_card_${game.id}"),
        shape = RoundedCornerShape(12.dp),
        color = if (isMatinee) extended.matineeCardSurface else colorScheme.surface,
        border = if (isMatinee) {
            BorderStroke(1.5.dp, extended.matineeCardBorder)
        } else {
            BorderStroke(1.dp, colorScheme.outline)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isMatinee) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colorScheme.primary.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    maxItemsInEachRow = 3,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isInProgress) {
                        StatusPill(
                            text = stringResource(R.string.status_in_progress),
                            accentColor = extended.inProgressAccent,
                            containerColor = extended.inProgressContainer
                        )
                    } else {
                        StatusPill(
                            text = stringResource(R.string.status_upcoming),
                            accentColor = colorScheme.onSurfaceVariant,
                            containerColor = colorScheme.surfaceVariant
                        )
                    }
                    if (game.isMatinee) {
                        LiveMatineeBadge()
                    }
                    if (isFavoriteTeamGame) {
                        StatusPill(
                            text = stringResource(R.string.badge_my_team),
                            accentColor = extended.ochreAccent,
                            containerColor = extended.ochreContainer,
                            icon = Icons.Rounded.Star
                        )
                    }
                    game.specialEventLabel?.let { eventLabel ->
                        SpecialEventBadge(
                            label = eventLabel,
                            modifier = Modifier.testTag("special_event_pill_${game.id}")
                        )
                    }
                }

                Text(
                    text = ukStartLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (game.isMatinee) colorScheme.onPrimaryContainer else colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeamMonogramBadge(
                    abbrev = game.awayTeam.abbrev,
                    isFavorite = game.awayTeam.abbrev.equals(favoriteTeamAbbrev, ignoreCase = true)
                )
                Text(
                    text = "${game.awayTeam.fullName} @ ${game.homeTeam.fullName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TeamMonogramBadge(
                    abbrev = game.homeTeam.abbrev,
                    isFavorite = game.homeTeam.abbrev.equals(favoriteTeamAbbrev, ignoreCase = true)
                )
            }

            // Quick Calendar Reminder Buttons: emphasize Watch Live for matinees, Watch Next Day for late-night
            CalendarActionRow(
                gameId = game.id,
                emphasizeLive = game.isMatinee,
                onScheduleWatchLive = onScheduleWatchLive,
                onScheduleWatchNextDay = onScheduleWatchNextDay
            )
        }
    }
}

@Composable
internal fun CalendarActionRow(
    gameId: Long,
    emphasizeLive: Boolean,
    onScheduleWatchLive: () -> Unit,
    onScheduleWatchNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (emphasizeLive) {
            Button(
                onClick = onScheduleWatchLive,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_live_button_$gameId"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_watch_live),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onScheduleWatchNextDay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_next_day_button_$gameId"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surfaceVariant,
                    contentColor = colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_watch_next_day),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }
        } else {
            OutlinedButton(
                onClick = onScheduleWatchLive,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_live_button_$gameId"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surfaceVariant,
                    contentColor = colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_watch_live),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1
                )
            }

            Button(
                onClick = onScheduleWatchNextDay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_next_day_button_$gameId"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_watch_next_day),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
