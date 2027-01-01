package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FieldLimits
import com.example.data.model.MatchRecord
import com.example.data.model.Opponent
import com.example.data.model.TennisAnalytics
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.OpponentListCard
import com.example.ui.components.ScreenCompactHeader
import com.example.ui.theme.LocalTennisColors
import com.example.ui.viewmodel.UiState

private enum class PlayersSort { NAME, MOST_MATCHES }

@Composable
fun PlayersScreen(
    opponentsState: UiState<List<Opponent>>,
    matchesState: UiState<List<MatchRecord>>,
    onCreateOpponentClick: () -> Unit,
    onOpponentClick: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(PlayersSort.NAME) }
    var showSearch by rememberSaveable { mutableStateOf(false) }

    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val opponents = (opponentsState as? UiState.Success)?.data ?: emptyList()

    val filteredH2h = remember(opponents, allMatches, query, sortMode) {
        val q = query.trim()
        val list = opponents
            .filter { opp ->
                q.isEmpty() ||
                    opp.fullName.contains(q, ignoreCase = true) ||
                    (opp.club?.contains(q, ignoreCase = true) == true)
            }
            .map { TennisAnalytics.computeHeadToHead(it, allMatches) }

        when (sortMode) {
            PlayersSort.NAME -> list.sortedBy { it.opponent.fullName.lowercase() }
            PlayersSort.MOST_MATCHES -> list.sortedByDescending { it.totalMatches }
        }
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
                title = stringResource(R.string.players_title),
            ) {
                HeaderCircleIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(
                        if (showSearch) R.string.matches_search_hide else R.string.matches_search_show
                    ),
                    active = showSearch || query.isNotBlank(),
                    showDot = query.isNotBlank() && !showSearch,
                    onClick = { showSearch = !showSearch },
                    modifier = Modifier.testTag("players_search_toggle"),
                )
                HeaderCircleIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.players_add_opponent),
                    active = true,
                    onClick = onCreateOpponentClick,
                    modifier = Modifier.testTag("add_player_button"),
                )
                ExpressiveTextButton(
                    onClick = {
                        sortMode = if (sortMode == PlayersSort.NAME) {
                            PlayersSort.MOST_MATCHES
                        } else {
                            PlayersSort.NAME
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier.testTag("players_sort_toggle"),
                ) {
                    Text(
                        text = stringResource(
                            if (sortMode == PlayersSort.NAME) {
                                R.string.players_sort_name_short
                            } else {
                                R.string.players_sort_matches_short
                            }
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(FieldLimits.SEARCH_QUERY) },
                    placeholder = { Text(stringResource(R.string.players_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = tennisColors.cardBorder,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp)
                        .testTag("players_search_input"),
                )
            }

            when (opponentsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                is UiState.Error -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(opponentsState.messageResId), color = tennisColors.warning)
                }
                is UiState.Success -> {
                    if (filteredH2h.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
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
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = tennisColors.textMuted,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.players_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.players_empty_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tennisColors.textMuted,
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filteredH2h, key = { it.opponent.id }) { h2h ->
                                OpponentListCard(
                                    h2h = h2h,
                                    onClick = { onOpponentClick(h2h.opponent.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
