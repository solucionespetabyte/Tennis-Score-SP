package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdvancedAnalytics
import com.example.data.model.CourtSurface
import com.example.data.model.MatchResult
import com.example.data.model.PeriodActivity
import com.example.data.model.SurfacePerformance
import com.example.ui.components.WinRateCircularChart
import com.example.ui.components.expressivePress
import com.example.ui.components.rememberExpressiveShape
import com.example.ui.theme.LocalTennisColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    analytics: AdvancedAnalytics,
    onOpponentClick: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Overview Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.stats_overview),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                StatMiniBlock(stringResource(R.string.home_matches), analytics.summary.totalMatches.toString())
                                StatMiniBlock(stringResource(R.string.home_wins), analytics.summary.wins.toString(), tennisColors.success)
                                StatMiniBlock(stringResource(R.string.home_losses), analytics.summary.losses.toString(), tennisColors.warning)
                            }
                        }
                        WinRateCircularChart(winRatePercent = analytics.summary.winRatePercent)
                    }
                }
            }

            // Recent Form (Last 10)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_recent_form),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (analytics.recentForm.isEmpty()) {
                            Text(stringResource(R.string.stats_no_data), color = tennisColors.textMuted)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                analytics.recentForm.forEach { res ->
                                    val (bg, fg, letter) = when (res) {
                                        MatchResult.WON -> Triple(tennisColors.successSoft, tennisColors.success, "W")
                                        MatchResult.LOST -> Triple(tennisColors.warningSoft, tennisColors.warning, "L")
                                        MatchResult.TIED -> Triple(tennisColors.amberSoft, tennisColors.amber, "T")
                                        MatchResult.INCOMPLETE -> Triple(MaterialTheme.colorScheme.surfaceVariant, tennisColors.textMuted, "I")
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(bg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Performance by Surface
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_by_surface),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        analytics.surfaceStats.forEach { perf ->
                            SurfaceBarRow(perf)
                        }
                    }
                }
            }

            // Advanced Analytics Grid
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_analytics),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnalyticsTile(
                                label = stringResource(R.string.stats_current_streak),
                                value = "${analytics.currentWinStreak}W",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_longest_streak),
                                value = "${analytics.longestWinStreak}W",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_avg_duration),
                                value = if (analytics.averageDurationMinutes > 0) "${analytics.averageDurationMinutes}m" else "-",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        analytics.mostPlayedOpponent?.let { h2h ->
                            AnalyticsOpponentRow(
                                label = stringResource(R.string.stats_most_played),
                                name = h2h.opponent.fullName,
                                detail = "${h2h.totalMatches} (${h2h.recordText})",
                                onClick = { onOpponentClick(h2h.opponent.id) },
                            )
                        }
                        analytics.mostDefeatedOpponent?.let { h2h ->
                            AnalyticsOpponentRow(
                                label = stringResource(R.string.stats_most_defeated),
                                name = h2h.opponent.fullName,
                                detail = "${h2h.wins} W (${h2h.recordText})",
                                onClick = { onOpponentClick(h2h.opponent.id) },
                            )
                        }
                        analytics.toughestOpponent?.let { h2h ->
                            AnalyticsOpponentRow(
                                label = stringResource(R.string.stats_toughest),
                                name = h2h.opponent.fullName,
                                detail = "${h2h.losses} L (${h2h.recordText})",
                                onClick = { onOpponentClick(h2h.opponent.id) },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnalyticsTile(
                                label = stringResource(R.string.stats_best_surface),
                                value = analytics.bestSurface?.let { "${surfaceTitle(it.surface)} (${it.winRatePercent}%)" } ?: "-",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_worst_surface),
                                value = analytics.worstSurface?.let { "${surfaceTitle(it.surface)} (${it.winRatePercent}%)" } ?: "-",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Monthly & Yearly Activity
            if (analytics.monthlyActivity.isNotEmpty()) {
                item {
                    ActivityBreakdownCard(
                        title = stringResource(R.string.stats_monthly_activity),
                        items = analytics.monthlyActivity,
                    )
                }
            }
            if (analytics.yearlyActivity.isNotEmpty()) {
                item {
                    ActivityBreakdownCard(
                        title = stringResource(R.string.stats_yearly_activity),
                        items = analytics.yearlyActivity,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniBlock(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun surfaceTitle(surface: CourtSurface): String = when (surface) {
    CourtSurface.HARD -> stringResource(R.string.surface_hard)
    CourtSurface.CLAY -> stringResource(R.string.surface_clay)
    CourtSurface.GRASS -> stringResource(R.string.surface_grass)
    CourtSurface.OTHER -> stringResource(R.string.surface_other)
}

@Composable
private fun SurfaceBarRow(perf: SurfacePerformance) {
    val tennisColors = LocalTennisColors.current
    val barColor = when (perf.surface) {
        CourtSurface.HARD -> tennisColors.surfaceHard
        CourtSurface.CLAY -> tennisColors.surfaceClay
        CourtSurface.GRASS -> tennisColors.surfaceGrass
        CourtSurface.OTHER -> tennisColors.surfaceOther
    }
    val targetFraction = (perf.winRatePercent.coerceIn(0, 100) / 100f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(550),
        label = "surface_progress",
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = surfaceTitle(perf.surface),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${perf.winRatePercent}% · ${perf.wins}W / ${perf.losses}L",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (animatedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
private fun AnalyticsTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AnalyticsOpponentRow(
    label: String,
    name: String,
    detail: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val rowShape = rememberExpressiveShape(
        pressed = pressed,
        restingRadius = 18.dp,
        pressedRadius = 12.dp,
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = rowShape,
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress(interactionSource, pressedScale = 0.98f)
            .clip(rowShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_open_player_profile),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ActivityBreakdownCard(
    title: String,
    items: List<PeriodActivity>,
) {
    val tennisColors = LocalTennisColors.current
    val maxMatches = (items.maxOfOrNull { it.matches } ?: 1).coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, tennisColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            items.forEach { period ->
                val fraction = (period.matches.toFloat() / maxMatches.toFloat()).coerceIn(0.08f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(min = 70.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(tennisColors.chartBar),
                        )
                    }
                    Text(
                        text = "${period.matches} (${period.wins}W)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
