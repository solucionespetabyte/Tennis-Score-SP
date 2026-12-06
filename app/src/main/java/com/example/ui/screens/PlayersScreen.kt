package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.MatchRecord
import com.example.data.model.Opponent
import com.example.data.model.TennisAnalytics
import com.example.ui.components.OpponentListCard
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

    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val opponents = (opponentsState as? UiState.Success)?.data ?: emptyList()

    val filteredH2h = remember(opponents, allMatches, query, sortMode) {
        val q = query.trim().lowercase()
        val list = opponents
            .filter { opp ->
                q.isEmpty() ||
                    opp.fullName.lowercase().contains(q) ||
                    (opp.club?.lowercase()?.contains(q) == true)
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
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.players_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
                Button(
                    onClick = onCreateOpponentClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tennisColors.tennisGreen,
                        contentColor = tennisColors.onTennisGreen,
                    ),
                    modifier = Modifier.testTag("add_player_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.players_add_opponent),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.players_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = tennisColors.cardBorder,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("players_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = sortMode == PlayersSort.NAME,
                    onClick = { sortMode = PlayersSort.NAME },
                    label = { Text(stringResource(R.string.players_sort_name)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tennisColors.tennisGreen,
                        selectedLabelColor = tennisColors.onTennisGreen,
                    ),
                )
                FilterChip(
                    selected = sortMode == PlayersSort.MOST_MATCHES,
                    onClick = { sortMode = PlayersSort.MOST_MATCHES },
                    label = { Text(stringResource(R.string.players_sort_matches)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tennisColors.tennisGreen,
                        selectedLabelColor = tennisColors.onTennisGreen,
                    ),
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
                    Text(opponentsState.message, color = tennisColors.warning)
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
                                shape = RoundedCornerShape(22.dp),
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
