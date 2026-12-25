package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MatchRecord
import com.example.data.model.Opponent
import com.example.data.model.RecordSummary
import com.example.data.model.TennisAnalytics
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.MatchSummaryCard
import com.example.ui.components.OpponentListCard
import com.example.ui.components.TennisTopHeader
import com.example.ui.components.WinRateCircularChart
import com.example.ui.theme.LocalTennisColors
import com.example.ui.viewmodel.UiState
import java.util.Calendar

@Composable
fun HomeScreen(
    userName: String,
    userNationality: String? = null,
    avatarUrl: String?,
    isOnline: Boolean,
    summary: RecordSummary,
    matchesState: UiState<List<MatchRecord>>,
    opponentsState: UiState<List<Opponent>>,
    playerNationalities: Map<String, String?> = emptyMap(),
    onAvatarClick: () -> Unit,
    onAddMatchClick: () -> Unit,
    onMatchClick: (String) -> Unit,
    onOpponentClick: (String) -> Unit,
    onViewAllMatches: () -> Unit,
    onViewAllPlayers: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    val firstName = userName.trim().split(" ").firstOrNull().orEmpty()
    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val activeMatches = remember(allMatches) { allMatches.filter { !it.archived } }
    val recentMatches = remember(activeMatches) { activeMatches.take(5) }
    val opponents = (opponentsState as? UiState.Success)?.data ?: emptyList()

    val recentOpponentsH2h = remember(activeMatches, opponents) {
        val recentIds = activeMatches.mapNotNull { it.opponentId.takeIf { id -> id.isNotBlank() } }.distinct()
        val ordered = recentIds.mapNotNull { id -> opponents.find { it.id == id } } +
            opponents.filter { o -> o.id !in recentIds }
        ordered.take(4).map { TennisAnalytics.computeHeadToHead(it, activeMatches) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                TennisTopHeader(
                    userName = userName,
                    avatarUrl = avatarUrl,
                    isOnline = isOnline,
                    onAvatarClick = onAvatarClick,
                )
            }

            // Greeting
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = buildString {
                            append(stringResource(greetingRes))
                            if (firstName.isNotEmpty()) {
                                append(", ")
                                append(firstName)
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Your Record Summary Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_your_record),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                RecordStatItem(
                                    label = stringResource(R.string.home_matches),
                                    value = summary.totalMatches.toString(),
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                )
                                RecordStatItem(
                                    label = stringResource(R.string.home_wins),
                                    value = summary.wins.toString(),
                                    valueColor = tennisColors.success,
                                )
                                RecordStatItem(
                                    label = stringResource(R.string.home_losses),
                                    value = summary.losses.toString(),
                                    valueColor = tennisColors.warning,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        WinRateCircularChart(winRatePercent = summary.winRatePercent)
                    }
                }
            }

            // Primary Action: Add Match CTA
            item {
                ExpressiveButton(
                    onClick = onAddMatchClick,
                    restingRadius = 24.dp,
                    pressedRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(56.dp)
                        .testTag("home_add_match_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_add_match_cta),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Recent Matches Section
            item {
                SectionHeaderRow(
                    title = stringResource(R.string.home_recent_matches),
                    actionLabel = stringResource(R.string.home_view_all),
                    onAction = onViewAllMatches,
                )
            }

            when (matchesState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> item {
                    EmptyNoticeCard(
                        icon = Icons.Rounded.SportsTennis,
                        title = stringResource(matchesState.messageResId),
                        subtitle = "",
                    )
                }
                is UiState.Success -> {
                    if (recentMatches.isEmpty()) {
                        item {
                            EmptyNoticeCard(
                                icon = Icons.Rounded.SportsTennis,
                                title = stringResource(R.string.home_empty_matches_title),
                                subtitle = stringResource(R.string.home_empty_matches_subtitle),
                            )
                        }
                    } else {
                        items(recentMatches, key = { it.id }) { match ->
                            MatchSummaryCard(
                                match = match,
                                userDisplayName = userName,
                                userNationality = userNationality,
                                playerNationalities = playerNationalities,
                                onClick = { onMatchClick(match.id) },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }

            // Opponent Preview Section
            item {
                SectionHeaderRow(
                    title = stringResource(R.string.home_recent_opponents),
                    actionLabel = stringResource(R.string.home_view_all),
                    onAction = onViewAllPlayers,
                )
            }

            if (recentOpponentsH2h.isEmpty()) {
                item {
                    EmptyNoticeCard(
                        icon = Icons.Rounded.Groups,
                        title = stringResource(R.string.home_empty_opponents_title),
                        subtitle = stringResource(R.string.home_empty_opponents_subtitle),
                    )
                }
            } else {
                items(recentOpponentsH2h, key = { it.opponent.id }) { h2h ->
                    OpponentListCard(
                        h2h = h2h,
                        onClick = { onOpponentClick(h2h.opponent.id) },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordStatItem(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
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
        ExpressiveTextButton(
            onClick = onAction,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun EmptyNoticeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val tennisColors = LocalTennisColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, tennisColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tennisColors.textMuted,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
