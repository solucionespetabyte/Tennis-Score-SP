package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdvancedAnalytics
import com.example.data.model.CourtSurface
import com.example.data.model.CurrentYearComparison
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.Opponent
import com.example.data.model.PeriodActivity
import com.example.data.model.SurfacePerformance
import com.example.data.model.TennisAnalytics
import com.example.ui.components.ExpressiveChipButton
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.ScreenCompactHeader
import com.example.ui.components.WinRateCircularChart
import com.example.ui.components.expressivePress
import com.example.ui.components.rememberAppLocale
import com.example.ui.components.rememberExpressiveShape
import com.example.ui.theme.LocalTennisColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    analytics: AdvancedAnalytics,
    onOpponentClick: (String) -> Unit,
    matches: List<MatchRecord> = emptyList(),
    opponents: List<Opponent> = emptyList(),
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()

    var showFilters by rememberSaveable { mutableStateOf(false) }
    var surfaceFilter by rememberSaveable { mutableStateOf<CourtSurface?>(null) }
    var formatFilter by rememberSaveable { mutableStateOf<MatchFormat?>(null) }

    val activeFilterCount = listOfNotNull(surfaceFilter, formatFilter).size
    val canFilter = matches.isNotEmpty()

    val displayedAnalytics = remember(analytics, matches, opponents, surfaceFilter, formatFilter, appLocale) {
        if (!canFilter || (surfaceFilter == null && formatFilter == null)) {
            analytics
        } else {
            val filteredMatches = matches.filter { m ->
                (surfaceFilter == null || m.surfaceEnum == surfaceFilter) &&
                    (formatFilter == null || m.formatEnum == formatFilter)
            }
            TennisAnalytics.computeAdvancedAnalytics(
                matches = filteredMatches,
                opponents = opponents,
                locale = appLocale,
            )
        }
    }

    val formatToggleLabel = when (formatFilter) {
        null -> stringResource(R.string.matches_filter_all)
        MatchFormat.SINGLES -> stringResource(R.string.format_singles)
        MatchFormat.DOUBLES -> stringResource(R.string.format_doubles)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .statusBarsPadding(),
        ) {
            ScreenCompactHeader(
                title = stringResource(R.string.stats_title),
            ) {
                if (canFilter) {
                    HeaderCircleIconButton(
                        icon = Icons.Rounded.FilterList,
                        contentDescription = stringResource(
                            if (showFilters) R.string.matches_filters_hide else R.string.matches_filters_show
                        ),
                        active = showFilters || activeFilterCount > 0,
                        badgeCount = activeFilterCount,
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier.testTag("stats_filters_toggle"),
                    )
                    ExpressiveTextButton(
                        onClick = {
                            formatFilter = when (formatFilter) {
                                null -> MatchFormat.SINGLES
                                MatchFormat.SINGLES -> MatchFormat.DOUBLES
                                MatchFormat.DOUBLES -> null
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        modifier = Modifier.testTag("stats_format_toggle"),
                    ) {
                        Text(
                            text = formatToggleLabel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = canFilter && showFilters) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveChipButton(
                        selected = surfaceFilter == null && formatFilter == null,
                        onClick = {
                            surfaceFilter = null
                            formatFilter = null
                        },
                        label = stringResource(R.string.matches_filter_all),
                    )
                    MatchFormat.entries.forEach { format ->
                        ExpressiveChipButton(
                            selected = formatFilter == format,
                            onClick = { formatFilter = if (formatFilter == format) null else format },
                            label = stringResource(
                                if (format == MatchFormat.SINGLES) R.string.format_singles else R.string.format_doubles
                            ),
                        )
                    }
                    CourtSurface.entries.forEach { surface ->
                        ExpressiveChipButton(
                            selected = surfaceFilter == surface,
                            onClick = { surfaceFilter = if (surfaceFilter == surface) null else surface },
                            label = surfaceTitle(surface),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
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
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_overview),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StatMiniBlock(stringResource(R.string.home_matches), displayedAnalytics.summary.totalMatches.toString())
                                    StatMiniBlock(stringResource(R.string.home_wins), displayedAnalytics.summary.wins.toString(), tennisColors.success)
                                    StatMiniBlock(stringResource(R.string.home_losses), displayedAnalytics.summary.losses.toString(), tennisColors.warning)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            WinRateCircularChart(winRatePercent = displayedAnalytics.summary.winRatePercent)
                        }
                    }
                }

            // Current Year vs All-Time Win Rate (shown when > 2 years of data exist)
            displayedAnalytics.currentYearComparison?.let { comparison ->
                item {
                    YearVsAllTimeComparisonCard(comparison = comparison)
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
                        if (displayedAnalytics.recentForm.isEmpty()) {
                            Text(stringResource(R.string.stats_no_data), color = tennisColors.textMuted)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                displayedAnalytics.recentForm.forEach { res ->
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
                        displayedAnalytics.surfaceStats.forEach { perf ->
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
                                value = "${displayedAnalytics.currentWinStreak}W",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_longest_streak),
                                value = "${displayedAnalytics.longestWinStreak}W",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_avg_duration),
                                value = if (displayedAnalytics.averageDurationMinutes > 0) "${displayedAnalytics.averageDurationMinutes}m" else "-",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        displayedAnalytics.mostPlayedOpponent?.let { h2h ->
                            AnalyticsOpponentRow(
                                label = stringResource(R.string.stats_most_played),
                                name = h2h.opponent.fullName,
                                detail = "${h2h.totalMatches} (${h2h.recordText})",
                                onClick = { onOpponentClick(h2h.opponent.id) },
                            )
                        }
                        displayedAnalytics.mostDefeatedOpponent?.let { h2h ->
                            AnalyticsOpponentRow(
                                label = stringResource(R.string.stats_most_defeated),
                                name = h2h.opponent.fullName,
                                detail = "${h2h.wins} W (${h2h.recordText})",
                                onClick = { onOpponentClick(h2h.opponent.id) },
                            )
                        }
                        displayedAnalytics.toughestOpponent?.let { h2h ->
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
                                value = displayedAnalytics.bestSurface?.let { "${surfaceTitle(it.surface)} (${it.winRatePercent}%)" } ?: "-",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsTile(
                                label = stringResource(R.string.stats_worst_surface),
                                value = displayedAnalytics.worstSurface?.let { "${surfaceTitle(it.surface)} (${it.winRatePercent}%)" } ?: "-",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Monthly & Yearly Activity
            if (displayedAnalytics.monthlyActivity.isNotEmpty()) {
                item {
                    ActivityBreakdownCard(
                        title = stringResource(R.string.stats_monthly_activity),
                        items = displayedAnalytics.monthlyActivity,
                        initialCollapsedCount = 6,
                        stateKey = "monthly_activity_expanded",
                    )
                }
            }
            if (displayedAnalytics.yearlyActivity.isNotEmpty()) {
                item {
                    ActivityBreakdownCard(
                        title = stringResource(R.string.stats_yearly_activity),
                        items = displayedAnalytics.yearlyActivity,
                        initialCollapsedCount = 12,
                        stateKey = "yearly_activity_expanded",
                    )
                }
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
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
private fun YearVsAllTimeComparisonCard(comparison: CurrentYearComparison) {
    val tennisColors = LocalTennisColors.current
    val delta = comparison.deltaPercent
    val (deltaBg, deltaFg, deltaText) = when {
        delta > 0 -> Triple(
            tennisColors.successSoft,
            tennisColors.success,
            stringResource(R.string.stats_vs_all_time_delta_up, delta),
        )
        delta < 0 -> Triple(
            tennisColors.warningSoft,
            tennisColors.warning,
            stringResource(R.string.stats_vs_all_time_delta_down, delta),
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(R.string.stats_vs_all_time_delta_even),
        )
    }

    val yearFraction by animateFloatAsState(
        targetValue = (comparison.currentYearSummary.winRatePercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(550),
        label = "year_win_rate_bar",
    )
    val allTimeFraction by animateFloatAsState(
        targetValue = (comparison.allTimeSummary.winRatePercent.coerceIn(0, 100) / 100f),
        animationSpec = tween(550),
        label = "all_time_win_rate_bar",
    )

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_year_comparison_title, comparison.year),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = deltaBg,
                    shape = CircleShape,
                ) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = deltaFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ComparisonColumn(
                    label = stringResource(R.string.stats_current_year_label, comparison.year),
                    winRatePercent = comparison.currentYearSummary.winRatePercent,
                    wins = comparison.currentYearSummary.wins,
                    losses = comparison.currentYearSummary.losses,
                    totalMatches = comparison.currentYearSummary.totalMatches,
                    fraction = yearFraction,
                    barColor = tennisColors.success,
                    modifier = Modifier.weight(1f),
                )
                ComparisonColumn(
                    label = stringResource(R.string.stats_all_time_label),
                    winRatePercent = comparison.allTimeSummary.winRatePercent,
                    wins = comparison.allTimeSummary.wins,
                    losses = comparison.allTimeSummary.losses,
                    totalMatches = comparison.allTimeSummary.totalMatches,
                    fraction = allTimeFraction,
                    barColor = tennisColors.chartBar,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ComparisonColumn(
    label: String,
    winRatePercent: Int,
    wins: Int,
    losses: Int,
    totalMatches: Int,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$winRatePercent%",
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
            Text(
                text = "${wins}W - ${losses}L · $totalMatches",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActivityBreakdownCard(
    title: String,
    items: List<PeriodActivity>,
    initialCollapsedCount: Int? = null,
    stateKey: String = title,
) {
    val tennisColors = LocalTennisColors.current
    val maxMatches = (items.maxOfOrNull { it.matches } ?: 1).coerceAtLeast(1)
    var expanded by rememberSaveable(stateKey) { mutableStateOf(false) }
    val canCollapse = initialCollapsedCount != null && items.size > initialCollapsedCount
    val visibleItems = if (canCollapse && !expanded) items.take(initialCollapsedCount) else items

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (canCollapse) {
                    ExpressiveTextButton(onClick = { expanded = !expanded }) {
                        Text(
                            text = if (expanded) {
                                stringResource(R.string.stats_show_less)
                            } else {
                                stringResource(R.string.stats_show_all, items.size)
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            visibleItems.forEach { period ->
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
                        modifier = Modifier.widthIn(min = 72.dp),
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
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
