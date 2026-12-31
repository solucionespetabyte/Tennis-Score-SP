package com.example.ui.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.CourtSurface
import com.example.data.model.HeadToHeadSummary
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.formatFirstAndLastInitial
import com.example.data.model.splitFirstAndLastInitialSuffix
import com.example.ui.theme.LocalTennisColors
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScreenCompactHeader(
    title: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
fun HeaderCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    showDot: Boolean = false,
    badgeCount: Int = 0,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val tennisColors = LocalTennisColors.current
    val resolvedContainer = containerColor
        ?: if (active) tennisColors.tennisGreen else MaterialTheme.colorScheme.surfaceVariant
    val resolvedContent = contentColor
        ?: if (active) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurfaceVariant

    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                color = resolvedContainer,
                shape = CircleShape,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = resolvedContent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(tennisColors.warning),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tennisColors.warning),
                )
            }
        }
    }
}

@Composable
fun TennisTopHeader(
    userName: String,
    avatarUrl: String?,
    isOnline: Boolean,
    onAvatarClick: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val avatarInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val context = LocalContext.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                model = remember(context) {
                    ImageRequest.Builder(context)
                        .data(R.drawable.img_launcher_art)
                        .allowRgb565(true)
                        .build()
                },
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp)),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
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
                        fontWeight = FontWeight.Bold,
                        color = if (isOnline) tennisColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .expressivePress(avatarInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = avatarInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.cd_open_profile_settings),
                        onClick = onAvatarClick,
                    )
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
                            .background(tennisColors.tennisGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tennisColors.onTennisGreen,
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
    size: Dp = 108.dp,
    strokeWidth: Dp = 12.dp,
) {
    val tennisColors = LocalTennisColors.current
    val lossTrackColor = tennisColors.racingRed
    val winColor = tennisColors.jasmineGreen
    val sweepTarget = (winRatePercent.coerceIn(0, 100) / 100f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = sweepTarget,
        animationSpec = tween(durationMillis = 700),
        label = "win_rate_sweep",
    )

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = lossTrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
            )
            if (animatedSweep > 0f) {
                drawArc(
                    color = winColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = Stroke(
                        width = strokePx,
                        cap = if (animatedSweep >= 359.5f) StrokeCap.Butt else StrokeCap.Round,
                    ),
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
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun TieBreakBadge(
    compact: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    Surface(
        color = tennisColors.tennisGreenSoft,
        shape = CircleShape,
        border = BorderStroke(1.dp, tennisColors.tennisGreen.copy(alpha = 0.65f)),
        modifier = modifier.testTag("tie_break_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.match_tiebreak_badge),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (compact) {
                    stringResource(R.string.match_tiebreak_badge_short)
                } else {
                    stringResource(R.string.match_tiebreak_badge)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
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
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun rememberAppLocale(): Locale {
    val config = LocalContext.current.resources.configuration
    return remember(config) {
        val locales = config.locales
        if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }
}

fun formatMatchDate(millis: Long, locale: Locale = Locale.getDefault()): String {
    if (millis <= 0L) return ""
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(millis))
}

fun formatMatchTime(millis: Long, locale: Locale = Locale.getDefault()): String {
    if (millis <= 0L) return ""
    return DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(Date(millis))
}

fun formatMatchDateTime(millis: Long, locale: Locale = Locale.getDefault()): String {
    if (millis <= 0L) return ""
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(millis))
}

fun ratingEmoji(rating: Long?): String = when (rating?.toInt()) {
    1 -> "😫"
    2 -> "😕"
    3 -> "😐"
    4 -> "🙂"
    5 -> "🔥"
    else -> ""
}

fun formatMatchShareText(
    context: Context,
    match: MatchRecord,
    userDisplayName: String,
    locale: Locale = Locale.getDefault(),
): String {
    val resultLabel = when (match.resultEnum) {
        MatchResult.WON -> context.getString(R.string.result_won)
        MatchResult.LOST -> context.getString(R.string.result_lost)
        MatchResult.TIED -> context.getString(R.string.result_tied)
        MatchResult.INCOMPLETE -> context.getString(R.string.result_incomplete)
    }.uppercase(locale)
    val tbText = if (match.decidedByTieBreak) {
        " " + context.getString(R.string.match_share_tiebreak_suffix).trim()
    } else {
        ""
    }
    val userName = userDisplayName.trim().ifEmpty { context.getString(R.string.match_you) }
    val userSide = if (match.formatEnum == MatchFormat.DOUBLES) {
        listOfNotNull(
            userName,
            match.teammateName?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" / ")
    } else {
        userName
    }
    val opponentSide = if (match.formatEnum == MatchFormat.DOUBLES) {
        listOfNotNull(
            match.opponentName.trim().takeIf { it.isNotEmpty() },
            match.opponent2Name?.trim()?.takeIf { it.isNotEmpty() },
        ).joinToString(" / ")
    } else {
        match.opponentName.trim()
    }
    val surfaceLabel = when (match.surfaceEnum) {
        CourtSurface.HARD -> context.getString(R.string.surface_hard)
        CourtSurface.CLAY -> context.getString(R.string.surface_clay)
        CourtSurface.GRASS -> context.getString(R.string.surface_grass)
        CourtSurface.OTHER -> context.getString(R.string.surface_other)
    }
    val durationLabel = context.getString(R.string.match_detail_duration_min, match.durationMinutes.toInt())
    val dateTimeLabel = formatMatchDateTime(match.matchDateMillis, locale)
    val emoji = ratingEmoji(match.rating)
    val cleanNotes = match.notes?.trim()?.takeIf { it.isNotEmpty() }
    val metaLine = listOfNotNull(
        surfaceLabel,
        durationLabel,
        dateTimeLabel.takeIf { it.isNotEmpty() },
        emoji.takeIf { it.isNotEmpty() },
        cleanNotes,
    ).joinToString(" · ")
    val cleanLocation = match.location?.trim()?.takeIf { it.isNotEmpty() }

    return buildString {
        appendLine("#TennisScoreSP - **$resultLabel**$tbText")
        appendLine("$userSide vs")
        appendLine(opponentSide)
        appendLine(context.getString(R.string.match_share_score, match.scoreSummary))
        append(metaLine)
        if (cleanLocation != null) {
            appendLine()
            append(context.getString(R.string.match_share_location, cleanLocation))
        }
    }
}

fun formatMatchesShareText(
    context: Context,
    matches: List<MatchRecord>,
    userDisplayName: String,
    locale: Locale = Locale.getDefault(),
): String = matches.joinToString("\n\n---\n\n") { match ->
    formatMatchShareText(context, match, userDisplayName, locale)
}

@Composable
fun MatchupLinesBlock(
    match: MatchRecord,
    userDisplayName: String,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
    useFullNames: Boolean = false,
    showPerSetScores: Boolean = false,
    rowTextStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    val youFallback = stringResource(R.string.match_you)
    val sortedSets = remember(match.sets) { match.sets.sortedBy { it.setNumber } }
    val userWon = match.resultEnum == MatchResult.WON
    val oppWon = match.resultEnum == MatchResult.LOST
    val neutralResult = !userWon && !oppWon

    val row1Weight = when {
        userWon -> FontWeight.Bold
        neutralResult -> FontWeight.SemiBold
        else -> FontWeight.Medium
    }
    val row2Weight = when {
        oppWon -> FontWeight.Bold
        neutralResult -> FontWeight.SemiBold
        else -> FontWeight.Medium
    }
    val row1Color = if (userWon || neutralResult) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val row2Color = if (oppWon || neutralResult) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val compactFlag = !useFullNames
    val winnerCd = stringResource(R.string.cd_winner_indicator)
    // Pantone 2027 — Aqua Splash winner highlight shading
    val winnerTint = tennisColors.tennisGreenSoft.copy(alpha = 0.75f)
    val reserveCheckSlot = showPerSetScores && !neutralResult
    val isDoubles = match.formatEnum == MatchFormat.DOUBLES

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        // Side 1: You / Team 1 (Lines 1 & 2 in Doubles, Line 1 in Singles)
        ScoreboardSideRow(
            isWinner = userWon,
            winnerColor = tennisColors.success,
            winnerBackground = winnerTint,
            winnerContentDescription = winnerCd,
            reserveCheckSlot = reserveCheckSlot,
            scores = if (showPerSetScores) sortedSets.map { it.userGames to (it.userGames > it.opponentGames) } else emptyList(),
            scoreStyle = rowTextStyle.copy(fontFeatureSettings = "tnum"),
            scoreAccentColor = tennisColors.success,
            verticalPadding = if (isDoubles) 9.dp else 10.dp,
            isDoubles = isDoubles,
        ) {
            if (isDoubles) {
                val youLabel = if (useFullNames) {
                    userDisplayName.ifBlank { youFallback }
                } else {
                    formatFirstAndLastInitial(userDisplayName, fallback = youFallback)
                }
                val teammateLabel = if (useFullNames) {
                    match.teammateName?.takeIf { it.isNotBlank() } ?: "?"
                } else {
                    formatFirstAndLastInitial(match.teammateName.orEmpty(), fallback = "?")
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PlayerWithFlagInline(
                        name = youLabel,
                        countryCode = userNationality,
                        textStyle = rowTextStyle,
                        fontWeight = row1Weight,
                        textColor = row1Color,
                        compactFlag = compactFlag,
                    )
                    PlayerWithFlagInline(
                        name = teammateLabel,
                        countryCode = match.teammateId?.let { playerNationalities[it] },
                        textStyle = rowTextStyle,
                        fontWeight = row1Weight,
                        textColor = row1Color,
                        compactFlag = compactFlag,
                    )
                }
            } else {
                val youLabel = if (useFullNames) {
                    userDisplayName.ifBlank { youFallback }
                } else {
                    formatFirstAndLastInitial(userDisplayName, fallback = youFallback)
                }
                PlayerWithFlagInline(
                    name = youLabel,
                    countryCode = userNationality,
                    textStyle = rowTextStyle,
                    fontWeight = row1Weight,
                    textColor = row1Color,
                    compactFlag = compactFlag,
                )
            }
        }

        androidx.compose.material3.HorizontalDivider(
            color = tennisColors.cardBorder.copy(alpha = 0.5f),
        )

        // Side 2: Opponent / Team 2 (Lines 3 & 4 in Doubles, Line 2 in Singles)
        ScoreboardSideRow(
            isWinner = oppWon,
            winnerColor = tennisColors.warning,
            winnerBackground = winnerTint,
            winnerContentDescription = winnerCd,
            reserveCheckSlot = reserveCheckSlot,
            scores = if (showPerSetScores) sortedSets.map { it.opponentGames to (it.opponentGames > it.userGames) } else emptyList(),
            scoreStyle = rowTextStyle.copy(fontFeatureSettings = "tnum"),
            scoreAccentColor = tennisColors.warning,
            verticalPadding = if (isDoubles) 9.dp else 10.dp,
            isDoubles = isDoubles,
        ) {
            if (isDoubles) {
                val opp1Label = if (useFullNames) {
                    match.opponentName.ifBlank { "?" }
                } else {
                    formatFirstAndLastInitial(match.opponentName, fallback = "?")
                }
                val opp2Label = if (useFullNames) {
                    match.opponent2Name?.takeIf { it.isNotBlank() } ?: "?"
                } else {
                    formatFirstAndLastInitial(match.opponent2Name.orEmpty(), fallback = "?")
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PlayerWithFlagInline(
                        name = opp1Label,
                        countryCode = playerNationalities[match.opponentId],
                        textStyle = rowTextStyle,
                        fontWeight = row2Weight,
                        textColor = row2Color,
                        compactFlag = compactFlag,
                    )
                    PlayerWithFlagInline(
                        name = opp2Label,
                        countryCode = match.opponent2Id?.let { playerNationalities[it] },
                        textStyle = rowTextStyle,
                        fontWeight = row2Weight,
                        textColor = row2Color,
                        compactFlag = compactFlag,
                    )
                }
            } else {
                val oppLabel = if (useFullNames) {
                    match.opponentName.ifBlank { "?" }
                } else {
                    formatFirstAndLastInitial(match.opponentName, fallback = "?")
                }
                PlayerWithFlagInline(
                    name = oppLabel,
                    countryCode = playerNationalities[match.opponentId],
                    textStyle = rowTextStyle,
                    fontWeight = row2Weight,
                    textColor = row2Color,
                    compactFlag = compactFlag,
                )
            }
        }
    }
}

@Composable
private fun ScoreboardSideRow(
    isWinner: Boolean,
    winnerColor: Color,
    winnerBackground: Color,
    winnerContentDescription: String,
    reserveCheckSlot: Boolean,
    scores: List<Pair<Long, Boolean>>,
    scoreStyle: TextStyle,
    scoreAccentColor: Color,
    verticalPadding: Dp,
    isDoubles: Boolean,
    content: @Composable () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isWinner) winnerBackground else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(if (isDoubles) 38.dp else 20.dp)
                .clip(CircleShape)
                .background(if (isWinner) winnerColor else Color.Transparent)
                .then(
                    if (isWinner) {
                        Modifier.semantics { contentDescription = winnerContentDescription }
                    } else {
                        Modifier
                    }
                ),
        )
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
        if (scores.isNotEmpty() || reserveCheckSlot) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                scores.forEach { (games, wonSet) ->
                    Text(
                        text = games.toString(),
                        style = scoreStyle,
                        fontWeight = if (wonSet) FontWeight.Bold else FontWeight.Medium,
                        color = if (wonSet) scoreAccentColor else tennisColors.textMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.width(if (games >= 10L) 24.dp else 18.dp),
                    )
                }
                if (reserveCheckSlot) {
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isWinner) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = winnerColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerWithFlagInline(
    name: String,
    countryCode: String?,
    textStyle: TextStyle,
    fontWeight: FontWeight,
    textColor: Color,
    compactFlag: Boolean,
    modifier: Modifier = Modifier,
) {
    val (firstNamePart, initialSuffix) = remember(name) {
        splitFirstAndLastInitialSuffix(name)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NationalityFlagBadge(
            countryCode = countryCode,
            compact = compactFlag,
            decorative = true,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = firstNamePart,
            style = textStyle,
            fontWeight = fontWeight,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (initialSuffix != null) {
            Text(
                text = initialSuffix,
                style = textStyle,
                fontWeight = fontWeight,
                color = textColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun MatchSummaryCard(
    match: MatchRecord,
    userDisplayName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
    onLongClick: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cardShape = rememberExpressiveShape(
        pressed = pressed,
        selected = isSelected,
        restingRadius = 24.dp,
        selectedRadius = 24.dp,
        pressedRadius = 18.dp,
    )
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) {
            tennisColors.tennisGreenSoft.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = expressiveEffectSpring(),
        label = "match_card_bg",
    )
    val cardBorderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            tennisColors.cardBorder
        },
        animationSpec = expressiveEffectSpring(),
        label = "match_card_border",
    )
    val clickLabel = when {
        selectionMode && isSelected -> stringResource(R.string.cd_deselect_match)
        selectionMode -> stringResource(R.string.cd_select_match)
        else -> stringResource(R.string.cd_open_match_details)
    }

    Surface(
        color = cardBg,
        shape = cardShape,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interactionSource, pressedScale = 0.98f)
            .clip(cardShape)
            .semantics {
                if (selectionMode) {
                    selected = isSelected
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = if (selectionMode) Role.Checkbox else Role.Button,
                onClickLabel = clickLabel,
                onLongClickLabel = if (onLongClick != null && !selectionMode) {
                    stringResource(R.string.cd_select_match)
                } else {
                    null
                },
                onLongClick = if (onLongClick != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else {
                    null
                },
                onClick = onClick,
            )
            .testTag("match_card_${match.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (selectionMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else tennisColors.textMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(formatMatchDateTime(match.matchDateMillis, appLocale))
                            append(" · ")
                            append(stringResource(R.string.match_detail_duration_min, match.durationMinutes.toInt()))
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ResultBadge(match.resultEnum)
            }

            MatchupLinesBlock(
                match = match,
                userDisplayName = userDisplayName,
                userNationality = userNationality,
                playerNationalities = playerNationalities,
                showPerSetScores = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SurfaceBadge(match.surfaceEnum)
                    if (match.decidedByTieBreak) {
                        TieBreakBadge(compact = true)
                    }
                }
                if (match.sets.isEmpty()) {
                    Text(
                        text = match.scoreSummary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                    )
                } else if (match.rating != null) {
                    Text(
                        text = ratingEmoji(match.rating),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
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

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cardShape = rememberExpressiveShape(
        pressed = pressed,
        restingRadius = 24.dp,
        pressedRadius = 18.dp,
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = cardShape,
        border = BorderStroke(1.dp, tennisColors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interactionSource, pressedScale = 0.98f)
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_open_player_profile),
                onClick = onClick,
            )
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
                    .clip(RoundedCornerShape(16.dp))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    NationalityFlagBadge(
                        countryCode = opponent.nationality,
                        compact = true,
                        decorative = true,
                    )
                    Text(
                        text = opponent.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val matchCountLabel = if (h2h.totalMatches == 1) {
                    stringResource(R.string.players_one_match)
                } else {
                    stringResource(R.string.players_matches_count, h2h.totalMatches)
                }
                Text(
                    text = buildString {
                        append(matchCountLabel)
                        if (!opponent.club.isNullOrBlank()) {
                            append(" · ")
                            append(opponent.club)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(color = statusBg, shape = CircleShape) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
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
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val shape = rememberExpressiveShape(
                pressed = pressed,
                selected = selected,
                restingRadius = 18.dp,
                selectedRadius = 14.dp,
                pressedRadius = 10.dp,
            )
            Surface(
                color = if (selected) tennisColors.tennisGreenSoft else MaterialTheme.colorScheme.surface,
                shape = shape,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) tennisColors.tennisGreen else tennisColors.cardBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .expressivePress(interactionSource, pressedScale = 0.93f)
                    .clip(shape)
                    .semantics { this.selected = selected }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClickLabel = stringResource(R.string.cd_select_rating, value.toInt()),
                    ) {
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
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

enum class BottomTab(val route: String) {
    HOME("home"),
    MATCHES("matches"),
    ADD_MATCH("add_match"),
    PLAYERS("players"),
    STATS("stats"),
}

@Composable
fun TennisBottomBar(
    currentRoute: String?,
    onNavigate: (BottomTab) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabShape = rememberExpressiveShape(
        pressed = fabPressed,
        restingRadius = 22.dp,
        pressedRadius = 14.dp,
    )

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
                selected = currentRoute == BottomTab.MATCHES.route,
                icon = if (currentRoute == BottomTab.MATCHES.route) Icons.Rounded.SportsTennis else Icons.Outlined.SportsTennis,
                label = stringResource(R.string.nav_matches),
                onClick = { onNavigate(BottomTab.MATCHES) },
                modifier = Modifier.weight(1f).testTag("nav_matches"),
            )

            // Centered prominent Add Match button with M3 Expressive bounce + morph
            Box(
                modifier = Modifier.weight(1.1f),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = tennisColors.tennisGreen,
                    shape = fabShape,
                    modifier = Modifier
                        .size(width = 64.dp, height = 52.dp)
                        .expressivePress(fabInteraction, pressedScale = 0.90f)
                        .shadow(6.dp, fabShape)
                        .clip(fabShape)
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.nav_add_match),
                        ) {
                            onNavigate(BottomTab.ADD_MATCH)
                        }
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
                selected = currentRoute == BottomTab.PLAYERS.route,
                icon = if (currentRoute == BottomTab.PLAYERS.route) Icons.Rounded.Groups else Icons.Outlined.Groups,
                label = stringResource(R.string.nav_players),
                onClick = { onNavigate(BottomTab.PLAYERS) },
                modifier = Modifier.weight(1f).testTag("nav_players"),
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
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = expressiveEffectSpring(),
        label = "nav_tab_fg",
    )
    val pillBg by animateColorAsState(
        targetValue = if (selected) tennisColors.tennisGreenSoft else Color.Transparent,
        animationSpec = expressiveEffectSpring(),
        label = "nav_tab_bg",
    )
    val pillHorizontalPadding by animateDpAsState(
        targetValue = if (selected) 14.dp else 8.dp,
        animationSpec = expressiveSpatialSpring(),
        label = "nav_pill_width",
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .expressivePress(interactionSource, pressedScale = 0.92f)
            .clip(RoundedCornerShape(14.dp))
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClickLabel = label,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = pillHorizontalPadding, vertical = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
