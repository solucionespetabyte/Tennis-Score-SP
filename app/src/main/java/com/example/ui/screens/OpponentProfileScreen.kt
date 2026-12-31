package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MatchRecord
import com.example.data.model.Opponent
import com.example.data.model.TennisAnalytics
import com.example.data.model.countryDisplayName
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.MatchSummaryCard
import com.example.ui.components.NationalityFlagBadge
import com.example.ui.components.formatMatchDate
import com.example.ui.components.rememberAppLocale
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpponentProfileScreen(
    opponent: Opponent?,
    allMatches: List<MatchRecord>,
    userDisplayName: String,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMatchClick: (String) -> Unit,
    onDelete: suspend () -> Result<Unit>,
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.opponent_profile_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("opponent_profile_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (opponent != null) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("opponent_edit_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.opponent_edit_title))
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("opponent_delete_button")) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.opponent_delete),
                                tint = tennisColors.warning,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (opponent == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.players_empty_title), color = tennisColors.textMuted)
            }
            return@Scaffold
        }

        val h2h = remember(opponent, allMatches) {
            TennisAnalytics.computeHeadToHead(opponent, allMatches)
        }
        val vsMatches = remember(opponent, allMatches) {
            allMatches.filter { !it.archived && (it.opponentId == opponent.id || it.opponent2Id == opponent.id) }
                .sortedByDescending { it.matchDateMillis }
        }

        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header Profile Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(tennisColors.tennisGreen),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = opponent.initials,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tennisColors.onTennisGreen,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = opponent.fullName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val club = opponent.club?.takeIf { it.isNotBlank() }
                                    if (club != null) {
                                        Text(
                                            text = club,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    val countryName = countryDisplayName(opponent.nationality, appLocale)
                                    if (countryName != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            NationalityFlagBadge(
                                                countryCode = opponent.nationality,
                                                compact = true,
                                                decorative = true,
                                            )
                                            Text(
                                                text = countryName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // H2H Metrics Card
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
                                text = stringResource(R.string.opponent_h2h_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MetricCell(stringResource(R.string.home_matches), h2h.totalMatches.toString())
                                MetricCell(stringResource(R.string.home_wins), h2h.wins.toString(), tennisColors.success)
                                MetricCell(stringResource(R.string.home_losses), h2h.losses.toString(), tennisColors.warning)
                                MetricCell(stringResource(R.string.home_win_rate), "${h2h.winRatePercent}%")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                MetricCell(
                                    label = stringResource(R.string.opponent_last_match),
                                    value = h2h.lastMatchMillis?.let { formatMatchDate(it, appLocale) } ?: "-",
                                    modifier = Modifier.weight(1f),
                                )
                                MetricCell(
                                    label = stringResource(R.string.opponent_current_streak),
                                    value = h2h.currentStreakLabel,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Notes
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, tennisColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.opponent_notes_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                ExpressiveTextButton(
                                    onClick = onEdit,
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                ) {
                                    Text(stringResource(R.string.match_detail_edit), fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = opponent.notes?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.opponent_notes_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (opponent.notes.isNullOrBlank()) tennisColors.textMuted else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Match History
                item {
                    Text(
                        text = stringResource(R.string.opponent_match_history),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (vsMatches.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.home_empty_matches_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tennisColors.textMuted,
                        )
                    }
                } else {
                    items(vsMatches, key = { it.id }) { match ->
                        MatchSummaryCard(
                            match = match,
                            userDisplayName = userDisplayName,
                            userNationality = userNationality,
                            playerNationalities = playerNationalities,
                            onClick = { onMatchClick(match.id) },
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.opponent_delete),
            message = stringResource(R.string.opponent_delete_confirm),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    onDelete().onSuccess { onBack() }
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
