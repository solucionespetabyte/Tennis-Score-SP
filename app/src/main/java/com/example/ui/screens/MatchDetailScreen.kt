package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CourtSurface
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveOutlinedButton
import com.example.ui.components.MatchupLinesBlock
import com.example.ui.components.ResultBadge
import com.example.ui.components.SurfaceBadge
import com.example.ui.components.TieBreakBadge
import com.example.ui.components.formatMatchDateTime
import com.example.ui.components.ratingEmoji
import com.example.ui.components.rememberAppLocale
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MatchDetailScreen(
    match: MatchRecord?,
    userDisplayName: String,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: suspend () -> Result<Unit>,
    onStatusMessage: (String) -> Unit = {},
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shareError = stringResource(R.string.match_share_error)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.match_detail_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("match_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (match != null) {
                        IconButton(
                            onClick = {
                                val titleLine = if (match.formatEnum == MatchFormat.DOUBLES) {
                                    match.doublesDetailSubtitle(userDisplayName)
                                } else {
                                    "$userDisplayName vs ${match.opponentName}"
                                }
                                val resultLabel = when (match.resultEnum) {
                                    MatchResult.WON -> context.getString(R.string.result_won)
                                    MatchResult.LOST -> context.getString(R.string.result_lost)
                                    MatchResult.TIED -> context.getString(R.string.result_tied)
                                    MatchResult.INCOMPLETE -> context.getString(R.string.result_incomplete)
                                }
                                val surfaceLabel = when (match.surfaceEnum) {
                                    CourtSurface.HARD -> context.getString(R.string.surface_hard)
                                    CourtSurface.CLAY -> context.getString(R.string.surface_clay)
                                    CourtSurface.GRASS -> context.getString(R.string.surface_grass)
                                    CourtSurface.OTHER -> context.getString(R.string.surface_other)
                                }
                                val tbText = if (match.decidedByTieBreak) {
                                    context.getString(R.string.match_share_tiebreak_suffix)
                                } else {
                                    ""
                                }
                                val shareText = buildString {
                                    appendLine("TennisScoreSP · $resultLabel$tbText")
                                    appendLine(titleLine)
                                    appendLine(context.getString(R.string.match_share_score, match.scoreSummary))
                                    appendLine(
                                        context.getString(
                                            R.string.match_share_surface,
                                            surfaceLabel,
                                            match.durationMinutes.toInt(),
                                            formatMatchDateTime(match.matchDateMillis, appLocale),
                                        )
                                    )
                                    if (!match.location.isNullOrBlank()) {
                                        appendLine(context.getString(R.string.match_share_location, match.location))
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                } catch (_: Exception) {
                                    onStatusMessage(shareError)
                                }
                            },
                            modifier = Modifier.testTag("match_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.match_detail_share))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (match == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.matches_empty_title), color = tennisColors.textMuted)
            }
            return@Scaffold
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
                // Hero Match Card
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ResultBadge(match.resultEnum)
                                    SurfaceBadge(match.surfaceEnum)
                                    if (match.decidedByTieBreak) {
                                        TieBreakBadge(compact = false)
                                    }
                                }
                                if (match.rating != null) {
                                    Text(
                                        text = "${ratingEmoji(match.rating)} ${match.rating}★",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            MatchupLinesBlock(
                                match = match,
                                userDisplayName = userDisplayName,
                                userNationality = userNationality,
                                playerNationalities = playerNationalities,
                                useFullNames = true,
                                showPerSetScores = true,
                                rowTextStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                ),
                            )

                            HorizontalDivider(color = tennisColors.cardBorder)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = formatMatchDateTime(match.matchDateMillis, appLocale),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = stringResource(R.string.match_detail_duration_min, match.durationMinutes.toInt()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (!match.location.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = match.location,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Set Breakdown Card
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
                                text = stringResource(R.string.match_detail_sets),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            match.sets.sortedBy { it.setNumber }.forEach { setItem ->
                                val userWonSet = setItem.userGames > setItem.opponentGames
                                val oppWonSet = setItem.opponentGames > setItem.userGames
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.match_set_n, setItem.setNumber.toInt()),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = setItem.userGames.toString(),
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = if (userWonSet) tennisColors.success else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "–",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tennisColors.textMuted,
                                        )
                                        Text(
                                            text = setItem.opponentGames.toString(),
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = if (oppWonSet) tennisColors.warning else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Private Match Notes
                if (!match.notes.isNullOrBlank()) {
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
                                Text(
                                    text = stringResource(R.string.match_notes_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = match.notes,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }

                // Action Buttons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExpressiveButton(
                            onClick = onEdit,
                            restingRadius = 24.dp,
                            pressedRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("match_edit_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.match_detail_edit), fontWeight = FontWeight.Bold)
                        }
                        ExpressiveOutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            restingRadius = 24.dp,
                            pressedRadius = 14.dp,
                            border = BorderStroke(1.dp, tennisColors.warning.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = tennisColors.warning),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("match_delete_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.match_detail_delete), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.match_detail_delete),
            message = stringResource(R.string.match_detail_delete_confirm),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch { onDelete().onSuccess { onBack() } }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
