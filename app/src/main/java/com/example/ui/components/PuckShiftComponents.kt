package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsHockey
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ExcitementState
import com.example.model.ExcitementTier
import com.example.model.NhlTeams
import com.example.model.UK_ZONE_ID
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PuckShiftThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayHeaderFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)

@Composable
fun ArenaHeroHeader(
    title: String,
    subtitle: String,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = PuckShiftThemeTokens.extended

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(12.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_rink_header_1798038734383),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.background.copy(alpha = 0.55f),
                            colorScheme.surface.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colorScheme.background.copy(alpha = 0.72f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorScheme.primaryContainer.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.spoiler_free_badge).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (onRefresh != null) {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !isRefreshing,
                        modifier = Modifier.testTag("hero_refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.refresh_content_desc),
                                tint = colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Subtle crisp border overlay
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {}
    }
}

@Composable
fun TeamMonogramBadge(
    abbrev: String,
    isFavorite: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = NhlTeams.paletteFor(abbrev)
    val primaryColor = Color(palette.primaryHex)
    val secondaryColor = Color(palette.secondaryHex)
    val textColor = Color(palette.textHex)
    val colorScheme = MaterialTheme.colorScheme

    val topFill = lerp(primaryColor, Color.White, 0.08f)
    val bottomFill = lerp(primaryColor, Color.Black, 0.18f)
    val perimeterColor = when {
        isFavorite -> colorScheme.primary
        secondaryColor.luminance() >= 0.12f -> secondaryColor.copy(alpha = 0.85f)
        primaryColor.luminance() >= 0.10f -> Color.White.copy(alpha = 0.28f)
        else -> colorScheme.outline
    }

    Surface(
        modifier = modifier.size(42.dp),
        shape = RoundedCornerShape(11.dp),
        color = primaryColor,
        border = BorderStroke(
            width = if (isFavorite) 1.75.dp else 1.dp,
            color = perimeterColor
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(topFill, primaryColor, bottomFill)
                    )
                )
        ) {
            // Subtle top sheen for broadcast crest depth
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            Text(
                text = abbrev.take(3).uppercase(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp,
                letterSpacing = 0.4.sp,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 3.dp)
            )

            // Signature jersey trim stripe at the base of the emblem
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.Black.copy(alpha = 0.28f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(secondaryColor)
                )
            }
        }
    }
}

@Composable
fun TeamMiniMonogramPill(
    abbrev: String,
    modifier: Modifier = Modifier
) {
    val palette = NhlTeams.paletteFor(abbrev)
    val primaryColor = Color(palette.primaryHex)
    val secondaryColor = Color(palette.secondaryHex)
    val textColor = Color(palette.textHex)
    val borderColor = if (secondaryColor.luminance() >= 0.12f) {
        secondaryColor.copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.25f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = primaryColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = abbrev.take(3).uppercase(),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.3.sp,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    containerColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiveMatineeBadge(modifier: Modifier = Modifier) {
    val extended = PuckShiftThemeTokens.extended
    StatusPill(
        text = stringResource(R.string.badge_live_matinee),
        accentColor = extended.matineeAccent,
        containerColor = extended.matineeContainer,
        icon = Icons.Rounded.WbSunny,
        modifier = modifier
    )
}

@Composable
fun SpecialEventBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val extended = PuckShiftThemeTokens.extended
    val icon = if (label.contains("Global", ignoreCase = true)) {
        Icons.Rounded.Public
    } else {
        Icons.Rounded.EmojiEvents
    }
    StatusPill(
        text = label,
        accentColor = extended.specialEventAccent,
        containerColor = extended.specialEventContainer,
        icon = icon,
        modifier = modifier
    )
}

@Composable
fun ExcitementBadge(
    state: ExcitementState,
    isFavoriteTeamGame: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = PuckShiftThemeTokens.extended
    val colorScheme = MaterialTheme.colorScheme

    when (state) {
        ExcitementState.Idle,
        ExcitementState.Loading -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.8.dp,
                        color = colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.excitement_calculating),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        ExcitementState.Unavailable -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(12.dp),
                color = extended.skippableContainer,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                Text(
                    text = stringResource(R.string.excitement_unavailable),
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.skippableAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        is ExcitementState.Ready -> {
            val isMustWatch = state.result.tier == ExcitementTier.MUST_WATCH
            val (accent, container, labelRes) = when (state.result.tier) {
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
                    if (isFavoriteTeamGame) R.string.excitement_decisive else R.string.excitement_skippable
                )
            }

            val badgeContent: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(Locale.UK, "%.1f", state.result.score),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = accent
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isMustWatch) 0.7f else 0.45f))
                    )
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isMustWatch) FontWeight.Bold else FontWeight.SemiBold,
                        color = accent
                    )
                    if (onClick != null) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.excitement_breakdown_open_desc),
                            tint = accent.copy(alpha = if (isMustWatch) 0.85f else 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (onClick != null) {
                Surface(
                    onClick = onClick,
                    modifier = modifier,
                    shape = RoundedCornerShape(50),
                    color = container,
                    border = if (isMustWatch) null else BorderStroke(1.dp, colorScheme.outline),
                    content = badgeContent
                )
            } else {
                Surface(
                    modifier = modifier,
                    shape = RoundedCornerShape(50),
                    color = container,
                    border = if (isMustWatch) null else BorderStroke(1.dp, colorScheme.outline),
                    content = badgeContent
                )
            }
        }
    }
}

@Composable
fun DaySectionHeader(
    date: LocalDate,
    gameCount: Int,
    modifier: Modifier = Modifier
) {
    val todayUk = LocalDate.now(UK_ZONE_ID)
    val relativePrefix = when (date) {
        todayUk -> "Today · "
        todayUk.minusDays(1) -> "Yesterday · "
        todayUk.plusDays(1) -> "Tomorrow · "
        else -> ""
    }
    val label = "$relativePrefix${date.format(dayHeaderFormatter)}"
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = colorScheme.onSurface
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = PuckShiftThemeTokens.extended.cardBorder
        )
        Text(
            text = "$gameCount ${if (gameCount == 1) "game" else "games"}",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    body: String,
    icon: ImageVector = Icons.Rounded.SportsHockey,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceVariant,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ErrorStatePanel(
    title: String,
    body: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colorScheme.errorContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("error_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_retry))
            }
        }
    }
}
