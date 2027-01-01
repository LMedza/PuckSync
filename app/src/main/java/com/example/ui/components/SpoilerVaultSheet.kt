package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameUiModel
import com.example.model.NhlTeams
import com.example.model.SpoilerVaultData
import com.example.model.SpoilerVaultUiState
import com.example.model.ThreeStarItem
import com.example.model.UK_ZONE_ID
import com.example.model.VaultGoalEvent
import com.example.model.VaultPeriodScoring
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PuckShiftThemeTokens
import java.time.format.DateTimeFormatter
import java.util.Locale

private val vaultDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM · HH:mm z", Locale.UK)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpoilerVaultSheet(
    vaultState: SpoilerVaultUiState,
    onDismiss: () -> Unit,
    onRetry: (GameUiModel) -> Unit,
    onOpenPressers: (GameUiModel) -> Unit,
    onOpenReddit: (GameUiModel) -> Unit
) {
    if (vaultState is SpoilerVaultUiState.Closed) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val game = when (vaultState) {
        is SpoilerVaultUiState.Loading -> vaultState.game
        is SpoilerVaultUiState.Error -> vaultState.game
        is SpoilerVaultUiState.Loaded -> vaultState.game
        SpoilerVaultUiState.Closed -> return
    }

    val colorScheme = MaterialTheme.colorScheme
    val ukDateLabel = game.startTimeUtc.atZone(UK_ZONE_ID).format(vaultDateFormatter)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        modifier = Modifier.testTag("spoiler_vault_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.vault_sheet_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${game.awayTeam.displayCommonName} @ ${game.homeTeam.displayCommonName} · $ukDateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("vault_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.vault_close_content_desc),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            when (vaultState) {
                is SpoilerVaultUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                            Text(
                                text = stringResource(R.string.vault_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is SpoilerVaultUiState.Error -> {
                    ErrorStatePanel(
                        title = stringResource(R.string.vault_error_title),
                        body = stringResource(R.string.vault_error_body),
                        onRetry = { onRetry(vaultState.game) }
                    )
                }

                is SpoilerVaultUiState.Loaded -> {
                    val data = vaultState.data
                    SnapshotSection(data = data)
                    ScoringSummarySection(periods = data.scoringByPeriod)
                    PostGameLinksSection(
                        game = game,
                        onOpenPressers = { onOpenPressers(game) },
                        onOpenReddit = { onOpenReddit(game) }
                    )
                }

                SpoilerVaultUiState.Closed -> Unit
            }
        }
    }
}

@Composable
private fun SnapshotSection(data: SpoilerVaultData) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val awayWon = data.awayScore > data.homeScore
    val homeWon = data.homeScore > data.awayScore

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_snapshot_card"),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vault_section_snapshot).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = data.finalBadge,
                    accentColor = colorScheme.onPrimaryContainer,
                    containerColor = colorScheme.primaryContainer
                )
            }

            // Final Score Header: e.g. OTT 4 – 3 SEA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TeamMonogramBadge(abbrev = data.awayAbbrev, isFavorite = awayWon)
                    Text(
                        text = data.awayAbbrev,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (awayWon) colorScheme.onSurface else colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = data.awayScore.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = if (awayWon) colorScheme.onSurface else colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "–",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 24.sp,
                        color = extended.mutedText
                    )
                    Text(
                        text = data.homeScore.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = if (homeWon) colorScheme.onSurface else colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = data.homeAbbrev,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (homeWon) colorScheme.onSurface else colorScheme.onSurfaceVariant
                    )
                    TeamMonogramBadge(abbrev = data.homeAbbrev, isFavorite = homeWon)
                }
            }

            // Period Breakdown Grid
            if (data.periodScores.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Header Row
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "TEAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.mutedText,
                                modifier = Modifier.width(52.dp)
                            )
                            data.periodScores.forEach { period ->
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.mutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "T",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(34.dp)
                            )
                        }

                        HorizontalDivider(color = colorScheme.outline)

                        // Away Row
                        PeriodScoreTeamRow(
                            abbrev = data.awayAbbrev,
                            periodGoals = data.periodScores.map { it.awayGoals },
                            total = data.awayScore,
                            isWinner = awayWon
                        )

                        // Home Row
                        PeriodScoreTeamRow(
                            abbrev = data.homeAbbrev,
                            periodGoals = data.periodScores.map { it.homeGoals },
                            total = data.homeScore,
                            isWinner = homeWon
                        )
                    }
                }
            }

            // Shots on Goal Strip
            ShotsOnGoalStrip(
                awayAbbrev = data.awayAbbrev,
                homeAbbrev = data.homeAbbrev,
                awaySog = data.awaySog,
                homeSog = data.homeSog
            )

            // The Three Stars
            if (data.threeStars.isNotEmpty()) {
                HorizontalDivider(color = colorScheme.outline)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.vault_section_three_stars).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    data.threeStars.forEach { star ->
                        ThreeStarRow(item = star)
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodScoreTeamRow(
    abbrev: String,
    periodGoals: List<Int>,
    total: Int,
    isWinner: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = abbrev,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (isWinner) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
        periodGoals.forEach { goals ->
            Text(
                text = goals.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = total.toString(),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isWinner) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun ShotsOnGoalStrip(
    awayAbbrev: String,
    homeAbbrev: String,
    awaySog: Int,
    homeSog: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    val total = (awaySog + homeSog).coerceAtLeast(1)
    val awayWeight = (awaySog.toFloat() / total.toFloat()).coerceIn(0.15f, 0.85f)
    val homeWeight = 1f - awayWeight

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$awayAbbrev $awaySog",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = colorScheme.onSurface
            )
            Text(
                text = "SOG: $awaySog – $homeSog",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "$homeSog $homeAbbrev",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(awayWeight)
                    .height(6.dp)
                    .background(Color(NhlTeams.accentHexFor(awayAbbrev)))
            )
            Box(
                modifier = Modifier
                    .weight(homeWeight)
                    .height(6.dp)
                    .background(Color(NhlTeams.accentHexFor(homeAbbrev)))
            )
        }
    }
}

@Composable
private fun ThreeStarRow(item: ThreeStarItem) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val starBadgeColor = when (item.starNumber) {
        1 -> colorScheme.onPrimary
        2 -> colorScheme.onPrimaryContainer
        else -> colorScheme.onSurfaceVariant
    }
    val starBadgeBg = when (item.starNumber) {
        1 -> colorScheme.primary
        2 -> colorScheme.primaryContainer
        else -> colorScheme.surface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = starBadgeBg,
            border = if (item.starNumber == 1) null else BorderStroke(1.dp, colorScheme.outline),
            modifier = Modifier.size(30.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = starBadgeColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = item.starNumber.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = starBadgeColor
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.playerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.teamAbbrev,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(NhlTeams.accentHexFor(item.teamAbbrev))
                )
            }
        }

        Text(
            text = item.statLine,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScoringSummarySection(periods: List<VaultPeriodScoring>) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_scoring_card"),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.vault_section_scoring).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )

            if (periods.isEmpty()) {
                Text(
                    text = stringResource(R.string.vault_no_scoring_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
            } else {
                periods.forEachIndexed { idx, period ->
                    if (idx > 0) {
                        HorizontalDivider(color = colorScheme.outline)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = period.periodTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.primary
                        )

                        if (period.goals.isEmpty()) {
                            Text(
                                text = stringResource(R.string.vault_no_goals_period),
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText
                            )
                        } else {
                            period.goals.forEach { goal ->
                                GoalTimelineRow(goal = goal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalTimelineRow(goal: VaultGoalEvent) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = goal.timeInPeriod,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(44.dp)
                .padding(top = 2.dp)
        )

        TeamMiniMonogramPill(abbrev = goal.teamAbbrev)

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = goal.scorerName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!goal.situationTag.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = goal.situationTag,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = goal.assistsText,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PostGameLinksSection(
    game: GameUiModel,
    onOpenPressers: () -> Unit,
    onOpenReddit: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.vault_section_links).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        OutlinedButton(
            onClick = onOpenPressers,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vault_link_pressers_${game.id}"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colorScheme.surfaceVariant,
                contentColor = colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SmartDisplay,
                contentDescription = null,
                tint = colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.vault_link_pressers),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        OutlinedButton(
            onClick = onOpenReddit,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vault_link_reddit_${game.id}"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colorScheme.surfaceVariant,
                contentColor = colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.vault_link_reddit),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
