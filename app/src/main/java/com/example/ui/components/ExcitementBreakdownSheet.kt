@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExcitementCalculator
import com.example.model.ExcitementBreakdown
import com.example.model.ExcitementResult
import com.example.model.ExcitementTier
import com.example.model.GameUiModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PuckShiftThemeTokens
import java.util.Locale

data class ExcitementBreakdownSelection(
    val game: GameUiModel,
    val result: ExcitementResult,
    val isFavoriteTeamGame: Boolean = false
)

@Composable
fun ExcitementBreakdownSheet(
    selection: ExcitementBreakdownSelection?,
    onDismiss: () -> Unit
) {
    if (selection == null) return

    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val game = selection.game
    val result = selection.result
    val breakdown = result.breakdown
    val isMustWatch = result.tier == ExcitementTier.MUST_WATCH

    val (tierAccent, tierContainer, tierLabelRes) = when (result.tier) {
        ExcitementTier.MUST_WATCH -> Triple(
            extended.mustWatchAccent,
            extended.mustWatchContainer,
            R.string.excitement_must_watch
        )
        ExcitementTier.GOOD_GAME -> Triple(
            extended.goodGameAccent,
            extended.goodGameContainer,
            R.string.excitement_good_game
        )
        ExcitementTier.SOLID -> Triple(
            extended.solidAccent,
            extended.solidContainer,
            R.string.excitement_solid
        )
        ExcitementTier.SKIPPABLE -> Triple(
            extended.skippableAccent,
            extended.skippableContainer,
            if (selection.isFavoriteTeamGame) R.string.excitement_decisive else R.string.excitement_skippable
        )
    }

    val summarySentence = remember(result, game.specialEventLabel, selection.isFavoriteTeamGame) {
        ExcitementCalculator.buildExpectationSummary(
            result = result,
            specialEventLabel = game.specialEventLabel,
            isFavoriteTeamGame = selection.isFavoriteTeamGame
        )
    }

    var revealBars by remember(game.id) { mutableStateOf(false) }
    LaunchedEffect(game.id) {
        revealBars = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colorScheme.outline)
        },
        modifier = Modifier.testTag("excitement_breakdown_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.spoiler_free_badge).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimaryContainer,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Text(
                        text = stringResource(R.string.excitement_breakdown_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${game.awayTeam.fullName} @ ${game.homeTeam.fullName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("excitement_breakdown_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.excitement_breakdown_close_desc),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Hero Score + One-Sentence What to Expect Callout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isMustWatch) 1.5.dp else 1.dp,
                    color = if (isMustWatch) colorScheme.primary else colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = String.format(Locale.UK, "%.1f", result.score),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                                lineHeight = 38.sp,
                                color = if (isMustWatch) colorScheme.primary else colorScheme.onSurface,
                                modifier = Modifier.testTag("breakdown_score_value")
                            )
                            Text(
                                text = "/ 10",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tierContainer,
                            border = if (isMustWatch) null else BorderStroke(1.dp, colorScheme.outline)
                        ) {
                            Text(
                                text = stringResource(tierLabelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tierAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.outline)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.excitement_breakdown_what_to_expect).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onPrimaryContainer,
                                letterSpacing = 0.7.sp
                            )
                        }
                        Text(
                            text = summarySentence,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                            lineHeight = 21.sp,
                            modifier = Modifier.testTag("breakdown_expectation_summary")
                        )
                    }
                }
            }

            // Score Component Breakdown
            if (breakdown != null) {
                Text(
                    text = stringResource(R.string.excitement_breakdown_section_factors).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val (closenessTag, closenessDesc) = closenessDescriptor(breakdown.closeness)
                        BreakdownFactorRow(
                            title = stringResource(R.string.excitement_factor_closeness),
                            qualitativeLabel = closenessTag,
                            description = closenessDesc,
                            value = breakdown.closeness,
                            maxValue = ExcitementBreakdown.MAX_CLOSENESS,
                            reveal = revealBars,
                            highlightAccent = breakdown.closeness >= 3.8
                        )

                        HorizontalDivider(color = colorScheme.outline)

                        val (dramaTag, dramaDesc) = dramaDescriptor(breakdown.drama)
                        BreakdownFactorRow(
                            title = stringResource(R.string.excitement_factor_drama),
                            qualitativeLabel = dramaTag,
                            description = dramaDesc,
                            value = breakdown.drama,
                            maxValue = ExcitementBreakdown.MAX_DRAMA,
                            reveal = revealBars,
                            highlightAccent = breakdown.drama >= 2.2
                        )

                        HorizontalDivider(color = colorScheme.outline)

                        val (paceTag, paceDesc) = paceDescriptor(breakdown.pace)
                        val paceTags = remember(breakdown) {
                            ExcitementCalculator.paceHighlights(breakdown)
                        }
                        BreakdownFactorRow(
                            title = stringResource(R.string.excitement_factor_pace),
                            qualitativeLabel = paceTag,
                            description = paceDesc,
                            value = breakdown.pace,
                            maxValue = ExcitementBreakdown.MAX_PACE,
                            reveal = revealBars,
                            highlightAccent = breakdown.pace >= 1.6,
                            extraTags = paceTags
                        )

                        if (breakdown.standoutBonus > 0.0) {
                            HorizontalDivider(color = colorScheme.outline)
                            val standoutTags = remember(breakdown) {
                                ExcitementCalculator.standoutHighlights(breakdown)
                            }
                            StandoutPerformanceBonusRow(
                                bonus = breakdown.standoutBonus,
                                tags = standoutTags
                            )
                        }

                        if (breakdown.specialEventBonus > 0.0) {
                            HorizontalDivider(color = colorScheme.outline)
                            SpecialEventBonusRow(
                                eventLabel = game.specialEventLabel,
                                bonus = breakdown.specialEventBonus
                            )
                        }
                    }
                }
            }

            // Formula Transparency Footer
            val hasEvent = (breakdown?.specialEventBonus ?: 0.0) > 0.0
            val hasStandout = (breakdown?.standoutBonus ?: 0.0) > 0.0
            Text(
                text = stringResource(
                    when {
                        hasEvent && hasStandout -> R.string.excitement_formula_note_both
                        hasEvent -> R.string.excitement_formula_note_event
                        hasStandout -> R.string.excitement_formula_note_standout
                        else -> R.string.excitement_formula_note
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun BreakdownFactorRow(
    title: String,
    qualitativeLabel: String,
    description: String,
    value: Double,
    maxValue: Double,
    reveal: Boolean,
    highlightAccent: Boolean,
    extraTags: List<String> = emptyList()
) {
    val colorScheme = MaterialTheme.colorScheme
    val targetFraction = (value / maxValue).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = if (reveal) targetFraction else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "breakdown_bar_$title"
    )
    val barColor = if (highlightAccent) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.72f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (highlightAccent) colorScheme.primaryContainer else colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (highlightAccent) colorScheme.primary.copy(alpha = 0.5f) else colorScheme.outline
                    )
                ) {
                    Text(
                        text = qualitativeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlightAccent) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = String.format(Locale.UK, "%.1f / %.1f", value, maxValue),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (highlightAccent) colorScheme.primary else colorScheme.onSurface
            )
        }

        // Sleek horizontal score bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )

        if (extraTags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                extraTags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandoutPerformanceBonusRow(
    bonus: Double,
    tags: List<String>
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("breakdown_standout_row"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.excitement_factor_standout),
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface
                    )
                }
                Text(
                    text = "Marquee individual outing adds replay value without revealing which team or player starred.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = colorScheme.primaryContainer,
                border = BorderStroke(1.dp, colorScheme.primary)
            ) {
                Text(
                    text = String.format(Locale.UK, "+%.2f", bonus),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecialEventBonusRow(
    eventLabel: String?,
    bonus: Double
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayLabel = eventLabel?.takeIf { it.isNotBlank() } ?: "Special Event"
    val icon = if (displayLabel.contains("Global", ignoreCase = true)) {
        Icons.Rounded.Public
    } else {
        Icons.Rounded.EmojiEvents
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.excitement_factor_special_event),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )
            }
            Text(
                text = "Marquee $displayLabel showcase atmosphere adds extra watchability.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = colorScheme.primaryContainer,
            border = BorderStroke(1.dp, colorScheme.primary)
        ) {
            Text(
                text = String.format(Locale.UK, "+%.2f", bonus),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

private fun closenessDescriptor(closeness: Double): Pair<String, String> = when {
    closeness >= 3.8 -> "Down to the Wire" to
        "Stays tightly contested right into the final moments without tipping whether extra time is needed."
    closeness >= 2.8 -> "Competitive" to
        "Remains within striking distance late enough to keep tension alive in the third."
    closeness >= 1.5 -> "Comfortable" to
        "One side eventually builds breathing room, though stretches stay lively."
    closeness >= 0.7 -> "Decisive" to
        "The margin opens up noticeably before the final horn."
    else -> "One-Sided" to
        "A heavily lopsided finish with very limited late scoreboard drama."
}

private fun dramaDescriptor(drama: Double): Pair<String, String> = when {
    drama >= 2.4 -> "Roller-Coaster" to
        "Multiple lead changes and equalizers keep momentum swinging back and forth."
    drama >= 1.2 -> "Momentum Shifts" to
        "Meaningful swings and timely pushbacks keep both benches on edge."
    drama >= 0.4 -> "Modest Swings" to
        "A key equalizer or surge adds a burst of tension along the way."
    else -> "Wire-to-Wire" to
        "Steady game script with little back-and-forth on the scoreboard."
}

private fun paceDescriptor(pace: Double): Pair<String, String> = when {
    pace >= 1.8 -> "Relentless" to
        "High-event hockey driven by heavy shot volume, physicality, and special-teams action."
    pace >= 1.1 -> "Lively" to
        "Up-tempo flow with consistent scoring chances and physical edge."
    pace >= 0.55 -> "Balanced" to
        "Typical NHL tempo with a steady mix of chances and defensive structure."
    else -> "Measured" to
        "Lower-event, structured pace with fewer shots, hits, and penalty whistles."
}
