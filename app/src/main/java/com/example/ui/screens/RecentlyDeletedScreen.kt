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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MatchRecord
import com.example.data.model.Opponent
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.MatchupLinesBlock
import com.example.ui.components.NationalityFlagBadge
import com.example.ui.components.ResultBadge
import com.example.ui.components.TieBreakBadge
import com.example.ui.components.formatMatchDateTime
import com.example.ui.components.rememberAppLocale
import com.example.ui.theme.LocalTennisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentlyDeletedScreen(
    deletedMatches: List<MatchRecord>,
    deletedOpponents: List<Opponent>,
    userDisplayName: String,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
    onBack: () -> Unit,
    onRestoreMatch: (String) -> Unit,
    onDeleteMatchForever: (String) -> Unit,
    onRestoreOpponent: (String) -> Unit,
    onDeleteOpponentForever: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    var pendingPurgeMatch by remember { mutableStateOf<MatchRecord?>(null) }
    var pendingPurgeOpponent by remember { mutableStateOf<Opponent?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.profile_recently_deleted),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recently_deleted_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (deletedMatches.isEmpty() && deletedOpponents.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = tennisColors.textMuted,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = stringResource(R.string.recently_deleted_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.recently_deleted_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tennisColors.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (deletedMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.recently_deleted_matches),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(deletedMatches, key = { "match_${it.id}" }) { match ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, tennisColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        MatchupLinesBlock(
                                            match = match,
                                            userDisplayName = userDisplayName,
                                            userNationality = userNationality,
                                            playerNationalities = playerNationalities,
                                        )
                                        Text(
                                            text = "${formatMatchDateTime(match.matchDateMillis, appLocale)} · ${match.scoreSummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (match.decidedByTieBreak) {
                                            TieBreakBadge(compact = true)
                                        }
                                        ResultBadge(match.resultEnum)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveButton(
                                        onClick = { onRestoreMatch(match.id) },
                                        restingRadius = 18.dp,
                                        pressedRadius = 12.dp,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 44.dp),
                                    ) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.recently_deleted_restore), fontWeight = FontWeight.Bold)
                                    }
                                    ExpressiveTextButton(
                                        onClick = { pendingPurgeMatch = match },
                                        colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.warning),
                                    ) {
                                        Text(stringResource(R.string.recently_deleted_purge), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (deletedOpponents.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.recently_deleted_players),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(deletedOpponents, key = { "opp_${it.id}" }) { opp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, tennisColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        NationalityFlagBadge(
                                            countryCode = opp.nationality,
                                            compact = true,
                                            decorative = true,
                                        )
                                        Text(
                                            text = opp.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (!opp.club.isNullOrBlank()) {
                                        Text(
                                            text = opp.club,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tennisColors.textMuted,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveButton(
                                        onClick = { onRestoreOpponent(opp.id) },
                                        restingRadius = 18.dp,
                                        pressedRadius = 12.dp,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 44.dp),
                                    ) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.recently_deleted_restore), fontWeight = FontWeight.Bold)
                                    }
                                    ExpressiveTextButton(
                                        onClick = { pendingPurgeOpponent = opp },
                                        colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.warning),
                                    ) {
                                        Text(stringResource(R.string.recently_deleted_purge), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingPurgeMatch?.let { match ->
        ExpressiveConfirmDialog(
            title = stringResource(R.string.recently_deleted_purge),
            message = stringResource(
                R.string.recently_deleted_match_purge_confirm,
                match.displayTitle(userDisplayName),
            ),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = true,
            onConfirm = {
                pendingPurgeMatch = null
                onDeleteMatchForever(match.id)
            },
            onDismiss = { pendingPurgeMatch = null },
        )
    }

    pendingPurgeOpponent?.let { opp ->
        ExpressiveConfirmDialog(
            title = stringResource(R.string.recently_deleted_purge),
            message = stringResource(R.string.recently_deleted_opponent_purge_confirm, opp.fullName),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = true,
            onConfirm = {
                pendingPurgeOpponent = null
                onDeleteOpponentForever(opp.id)
            },
            onDismiss = { pendingPurgeOpponent = null },
        )
    }
}
