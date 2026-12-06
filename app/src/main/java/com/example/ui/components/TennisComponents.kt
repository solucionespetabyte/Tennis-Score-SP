package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CourtSurface
import com.example.data.model.HeadToHeadSummary
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.ui.theme.LocalTennisColors
import java.text.DateFormat
import java.util.Date

@Composable
fun TennisTopHeader(
    userName: String,
    avatarUrl: String?,
    isOnline: Boolean,
    onAvatarClick: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_art),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp)),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = if (isOnline) tennisColors.successSoft else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) tennisColors.success else tennisColors.textMuted),
                    )
                    Text(
                        text = if (isOnline) stringResource(R.string.home_online) else stringResource(R.string.home_offline),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) tennisColors.success else tennisColors.textMuted,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick)
                    .testTag("profile_avatar_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = userName,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, tennisColors.cardBorder, CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tennisColors.tennisGreen,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) tennisColors.success else tennisColors.textMuted),
                )
            }
        }
    }
}

@Composable
fun WinRateCircularChart(
    winRatePercent: Int,
    size: Dp = 104.dp,
    strokeWidth: Dp = 11.dp,
) {
    val tennisColors = LocalTennisColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepTarget = (winRatePercent.coerceIn(0, 100) / 100f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = sweepTarget,
        animationSpec = tween(durationMillis = 650),
        label = "win_rate_sweep",
    )

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = tennisColors.tennisGreen,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$winRatePercent%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.home_win_rate),
                style = MaterialTheme.typography.labelSmall,
                color = tennisColors.textMuted,
            )
        }
    }
}

@Composable
fun ResultBadge(result: MatchResult) {
    val tennisColors = LocalTennisColors.current
    val (bg, fg, label) = when (result) {
        MatchResult.WON -> Triple(tennisColors.successSoft, tennisColors.success, stringResource(R.string.result_won))
        MatchResult.LOST -> Triple(tennisColors.warningSoft, tennisColors.warning, stringResource(R.string.result_lost))
        MatchResult.TIED -> Triple(tennisColors.amberSoft, tennisColors.amber, stringResource(R.string.result_tied))
        MatchResult.INCOMPLETE -> Triple(MaterialTheme.colorScheme.surfaceVariant, tennisColors.textMuted, stringResource(R.string.result_incomplete))
    }
    Surface(color = bg, shape = CircleShape) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun SurfaceBadge(surface: CourtSurface) {
    val tennisColors = LocalTennisColors.current
    val (dotColor, label) = when (surface) {
        CourtSurface.HARD -> tennisColors.surfaceHard to stringResource(R.string.surface_hard)
        CourtSurface.CLAY -> tennisColors.surfaceClay to stringResource(R.string.surface_clay)
        CourtSurface.GRASS -> tennisColors.surfaceGrass to stringResource(R.string.surface_grass)
        CourtSurface.OTHER -> tennisColors.surfaceOther to stringResource(R.string.surface_other)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun formatMatchDate(millis: Long): String {
    if (millis <= 0L) return ""
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
}

fun formatMatchTime(millis: Long): String {
    if (millis <= 0L) return ""
    return DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))
}

fun formatMatchDateTime(millis: Long): String {
    if (millis <= 0L) return ""
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
}

fun ratingEmoji(rating: Long?): String = when (rating?.toInt()) {
    1 -> "😫"
    2 -> "😕"
    3 -> "😐"
    4 -> "🙂"
    5 -> "🔥"
    else -> ""
}

@Composable
fun MatchSummaryCard(
    match: MatchRecord,
    userDisplayName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, tennisColors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("match_card_${match.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = match.displayTitle(userDisplayName),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (match.formatEnum == MatchFormat.DOUBLES) {
                            Surface(
                                color = tennisColors.tennisGreenSoft,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = "2v2",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (match.rating != null) {
                            Text(
                                text = ratingEmoji(match.rating),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(formatMatchDateTime(match.matchDateMillis))
                            append(" · ")
                            append(stringResource(R.string.match_detail_duration_min, match.durationMinutes.toInt()))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tennisColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ResultBadge(match.resultEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SurfaceBadge(match.surfaceEnum)
                Text(
                    text = match.scoreSummary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun OpponentListCard(
    h2h: HeadToHeadSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    val opponent = h2h.opponent
    val diff = h2h.leadDiff
    val (statusBg, statusFg, statusText) = when {
        h2h.totalMatches == 0 -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            tennisColors.textMuted,
            "0 - 0",
        )
        diff > 0 -> Triple(
            tennisColors.successSoft,
            tennisColors.success,
            stringResource(R.string.players_h2h_lead, diff),
        )
        diff < 0 -> Triple(
            tennisColors.warningSoft,
            tennisColors.warning,
            stringResource(R.string.players_h2h_behind, diff),
        )
        else -> Triple(
            tennisColors.amberSoft,
            tennisColors.amber,
            stringResource(R.string.players_h2h_tied),
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, tennisColors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("opponent_card_${opponent.id}"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(tennisColors.tennisGreenSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = opponent.initials,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = opponent.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val matchCountLabel = if (h2h.totalMatches == 1) {
                    stringResource(R.string.players_one_match)
                } else {
                    stringResource(R.string.players_matches_count, h2h.totalMatches)
                }
                Text(
                    text = buildString {
                        append("Tennis · ")
                        append(matchCountLabel)
                        if (!opponent.club.isNullOrBlank()) {
                            append(" · ")
                            append(opponent.club)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tennisColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = h2h.recordText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Surface(color = statusBg, shape = CircleShape) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RatingPickerRow(
    selectedRating: Long?,
    onSelectRating: (Long?) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val items = listOf(
        1L to "😫",
        2L to "😕",
        3L to "😐",
        4L to "🙂",
        5L to "🔥",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (value, emoji) ->
            val selected = selectedRating == value
            Surface(
                color = if (selected) tennisColors.tennisGreenSoft else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) tennisColors.tennisGreen else tennisColors.cardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onSelectRating(if (selected) null else value)
                    }
                    .testTag("rating_option_$value"),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = emoji, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "$value★",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else tennisColors.textMuted,
                    )
                }
            }
        }
    }
}

enum class BottomTab(val route: String) {
    HOME("home"),
    PLAYERS("players"),
    ADD_MATCH("add_match"),
    MATCHES("matches"),
    STATS("stats"),
}

@Composable
fun TennisBottomBar(
    currentRoute: String?,
    onNavigate: (BottomTab) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, tennisColors.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTabItem(
                selected = currentRoute == BottomTab.HOME.route,
                icon = if (currentRoute == BottomTab.HOME.route) Icons.Rounded.Home else Icons.Outlined.Home,
                label = stringResource(R.string.nav_home),
                onClick = { onNavigate(BottomTab.HOME) },
                modifier = Modifier.weight(1f).testTag("nav_home"),
            )
            BottomNavTabItem(
                selected = currentRoute == BottomTab.PLAYERS.route,
                icon = if (currentRoute == BottomTab.PLAYERS.route) Icons.Rounded.Groups else Icons.Outlined.Groups,
                label = stringResource(R.string.nav_players),
                onClick = { onNavigate(BottomTab.PLAYERS) },
                modifier = Modifier.weight(1f).testTag("nav_players"),
            )

            // Centered prominent Add Match button
            Box(
                modifier = Modifier
                    .weight(1.1f),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = tennisColors.tennisGreen,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .size(width = 62.dp, height = 52.dp)
                        .shadow(6.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigate(BottomTab.ADD_MATCH) }
                        .testTag("nav_add_match"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.nav_add_match),
                            tint = tennisColors.onTennisGreen,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            BottomNavTabItem(
                selected = currentRoute == BottomTab.MATCHES.route,
                icon = if (currentRoute == BottomTab.MATCHES.route) Icons.Rounded.SportsTennis else Icons.Outlined.SportsTennis,
                label = stringResource(R.string.nav_matches),
                onClick = { onNavigate(BottomTab.MATCHES) },
                modifier = Modifier.weight(1f).testTag("nav_matches"),
            )
            BottomNavTabItem(
                selected = currentRoute == BottomTab.STATS.route,
                icon = if (currentRoute == BottomTab.STATS.route) Icons.Rounded.BarChart else Icons.Outlined.BarChart,
                label = stringResource(R.string.nav_stats),
                onClick = { onNavigate(BottomTab.STATS) },
                modifier = Modifier.weight(1f).testTag("nav_stats"),
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    val contentColor = if (selected) MaterialTheme.colorScheme.onBackground else tennisColors.textMuted
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) tennisColors.tennisGreenSoft else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
