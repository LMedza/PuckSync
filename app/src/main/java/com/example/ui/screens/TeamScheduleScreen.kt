package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameUiModel
import com.example.model.NhlTeams
import com.example.model.TeamScheduleFilter
import com.example.model.UK_ZONE_ID
import com.example.ui.components.ArenaHeroHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorStatePanel
import com.example.ui.components.LiveMatineeBadge
import com.example.ui.components.SpecialEventBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamMonogramBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PuckShiftThemeTokens
import com.example.viewmodel.PuckShiftUiState
import java.time.format.DateTimeFormatter
import java.util.Locale

private val teamScheduleDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM · HH:mm z", Locale.UK)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScheduleScreen(
    uiState: PuckShiftUiState,
    onSelectFilter: (TeamScheduleFilter) -> Unit,
    onRefresh: () -> Unit,
    onScheduleWatchLive: (GameUiModel) -> Unit,
    onScheduleWatchNextDay: (GameUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val teamOption = NhlTeams.findByAbbrev(uiState.settings.favoriteTeamAbbrev)
    val games = uiState.filteredTeamSchedule

    PullToRefreshBox(
        isRefreshing = uiState.isTeamScheduleRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("team_schedule_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "team_hero") {
                ArenaHeroHeader(
                    title = teamOption.fullName,
                    subtitle = "${stringResource(R.string.team_schedule_subtitle)} · ${teamOption.abbrev}",
                    onRefresh = onRefresh,
                    isRefreshing = uiState.isTeamScheduleRefreshing
                )
            }

            item(key = "team_filters") {
                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorScheme.primaryContainer,
                    selectedLabelColor = colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = colorScheme.onPrimaryContainer,
                    containerColor = colorScheme.surface,
                    labelColor = colorScheme.onSurfaceVariant,
                    iconColor = colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        val selected = uiState.teamScheduleFilter == TeamScheduleFilter.ALL_UPCOMING
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(TeamScheduleFilter.ALL_UPCOMING) },
                            label = { Text(stringResource(R.string.filter_all_upcoming)) },
                            leadingIcon = if (selected) {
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
                                selected = selected,
                                borderColor = colorScheme.outline,
                                selectedBorderColor = colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.testTag("chip_team_all_upcoming")
                        )
                    }
                    item {
                        val selected = uiState.teamScheduleFilter == TeamScheduleFilter.THIS_MONTH
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(TeamScheduleFilter.THIS_MONTH) },
                            label = { Text(stringResource(R.string.filter_this_month)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colorScheme.outline,
                                selectedBorderColor = colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.testTag("chip_team_this_month")
                        )
                    }
                    item {
                        val selected = uiState.teamScheduleFilter == TeamScheduleFilter.MATINEES_ONLY
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(TeamScheduleFilter.MATINEES_ONLY) },
                            label = { Text(stringResource(R.string.filter_matinees_only)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = colorScheme.outline,
                                selectedBorderColor = colorScheme.primary,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.testTag("chip_team_matinees_only")
                        )
                    }
                }
            }

            when {
                uiState.isTeamScheduleLoading -> {
                    item(key = "team_loading") {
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
                                    text = "Loading ${teamOption.commonName} season schedule…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                uiState.teamScheduleError != null && uiState.teamScheduleGames.isEmpty() -> {
                    item(key = "team_error") {
                        ErrorStatePanel(
                            title = stringResource(R.string.error_network_title),
                            body = stringResource(R.string.error_network_body),
                            onRetry = onRefresh
                        )
                    }
                }

                games.isEmpty() -> {
                    item(key = "team_empty") {
                        EmptyStatePanel(
                            title = stringResource(R.string.empty_team_schedule_title),
                            body = stringResource(R.string.empty_team_schedule_body)
                        )
                    }
                }

                else -> {
                    items(
                        items = games,
                        key = { "team_game_${it.id}" }
                    ) { game ->
                        TeamFixtureCard(
                            game = game,
                            favoriteTeamAbbrev = teamOption.abbrev,
                            onScheduleWatchLive = { onScheduleWatchLive(game) },
                            onScheduleWatchNextDay = { onScheduleWatchNextDay(game) }
                        )
                    }
                }
            }

            item(key = "team_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamFixtureCard(
    game: GameUiModel,
    favoriteTeamAbbrev: String,
    onScheduleWatchLive: () -> Unit,
    onScheduleWatchNextDay: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val isHome = game.isHomeTeam(favoriteTeamAbbrev)
    val opponent = game.opponentOf(favoriteTeamAbbrev)
    val ukDateTimeText = game.startTimeUtc.atZone(UK_ZONE_ID).format(teamScheduleDateTimeFormatter)

    val isMatinee = game.isMatinee

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_fixture_card_${game.id}"),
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                maxItemsInEachRow = 3
            ) {
                StatusPill(
                    text = stringResource(if (isHome) R.string.tag_home else R.string.tag_away),
                    accentColor = if (isHome) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    containerColor = colorScheme.surfaceVariant
                )
                if (game.isMatinee) {
                    LiveMatineeBadge()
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeamMonogramBadge(abbrev = opponent.abbrev)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (isHome) "vs" else "@"} ${opponent.fullName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = ukDateTimeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (game.isMatinee) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                    )
                }
            }

            CalendarActionRow(
                gameId = game.id,
                emphasizeLive = game.isMatinee,
                onScheduleWatchLive = onScheduleWatchLive,
                onScheduleWatchNextDay = onScheduleWatchNextDay
            )
        }
    }
}
