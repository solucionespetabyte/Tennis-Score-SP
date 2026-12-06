package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourtSurface
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.ui.components.MatchSummaryCard
import com.example.ui.theme.LocalTennisColors
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

private enum class DateRangeFilter { ALL, DAYS_7, DAYS_30 }
private enum class MatchesSort { NEWEST, OLDEST, DURATION }

@Composable
fun MatchesScreen(
    matchesState: UiState<List<MatchRecord>>,
    userDisplayName: String,
    onMatchClick: (String) -> Unit,
    onSetArchived: (String, Boolean) -> Unit,
    onDeleteMatch: suspend (String) -> Result<Unit>,
) {
    val tennisColors = LocalTennisColors.current
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var surfaceFilter by rememberSaveable { mutableStateOf<CourtSurface?>(null) }
    var resultFilter by rememberSaveable { mutableStateOf<MatchResult?>(null) }
    var formatFilter by rememberSaveable { mutableStateOf<MatchFormat?>(null) }
    var dateRange by rememberSaveable { mutableStateOf(DateRangeFilter.ALL) }
    var sortMode by rememberSaveable { mutableStateOf(MatchesSort.NEWEST) }

    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(allMatches, query, showArchived, surfaceFilter, resultFilter, formatFilter, dateRange, sortMode) {
        val q = query.trim().lowercase()
        val now = System.currentTimeMillis()
        val cutoff = when (dateRange) {
            DateRangeFilter.ALL -> 0L
            DateRangeFilter.DAYS_7 -> now - 7L * 86_400_000L
            DateRangeFilter.DAYS_30 -> now - 30L * 86_400_000L
        }

        val list = allMatches.filter { m ->
            m.archived == showArchived &&
                (surfaceFilter == null || m.surfaceEnum == surfaceFilter) &&
                (resultFilter == null || m.resultEnum == resultFilter) &&
                (formatFilter == null || m.formatEnum == formatFilter) &&
                (cutoff == 0L || m.matchDateMillis >= cutoff) &&
                (q.isEmpty() ||
                    m.opponentName.lowercase().contains(q) ||
                    (m.opponent2Name?.lowercase()?.contains(q) == true) ||
                    (m.teammateName?.lowercase()?.contains(q) == true) ||
                    (m.opponentClub?.lowercase()?.contains(q) == true) ||
                    (m.location?.lowercase()?.contains(q) == true) ||
                    (m.notes?.lowercase()?.contains(q) == true))
        }

        when (sortMode) {
            MatchesSort.NEWEST -> list.sortedByDescending { it.matchDateMillis }
            MatchesSort.OLDEST -> list.sortedBy { it.matchDateMillis }
            MatchesSort.DURATION -> list.sortedByDescending { it.durationMinutes }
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
                    text = stringResource(R.string.matches_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
                TextButton(
                    onClick = {
                        sortMode = when (sortMode) {
                            MatchesSort.NEWEST -> MatchesSort.OLDEST
                            MatchesSort.OLDEST -> MatchesSort.DURATION
                            MatchesSort.DURATION -> MatchesSort.NEWEST
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                ) {
                    Text(
                        text = when (sortMode) {
                            MatchesSort.NEWEST -> "↓ Date"
                            MatchesSort.OLDEST -> "↑ Date"
                            MatchesSort.DURATION -> "↓ Duration"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            TabRow(
                selectedTabIndex = if (showArchived) 1 else 0,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                Tab(
                    selected = !showArchived,
                    onClick = { showArchived = false },
                    selectedContentColor = MaterialTheme.colorScheme.onBackground,
                    unselectedContentColor = tennisColors.textMuted,
                    text = { Text(stringResource(R.string.matches_tab_active)) },
                )
                Tab(
                    selected = showArchived,
                    onClick = { showArchived = true },
                    selectedContentColor = MaterialTheme.colorScheme.onBackground,
                    unselectedContentColor = tennisColors.textMuted,
                    text = { Text(stringResource(R.string.matches_tab_archived)) },
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.matches_search_hint)) },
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
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .testTag("matches_search_input"),
            )

            // Filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = surfaceFilter == null && resultFilter == null && formatFilter == null && dateRange == DateRangeFilter.ALL,
                    onClick = {
                        surfaceFilter = null
                        resultFilter = null
                        formatFilter = null
                        dateRange = DateRangeFilter.ALL
                    },
                    label = { Text(stringResource(R.string.matches_filter_all)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tennisColors.tennisGreen,
                        selectedLabelColor = tennisColors.onTennisGreen,
                    ),
                )
                CourtSurface.entries.forEach { s ->
                    val label = when (s) {
                        CourtSurface.HARD -> stringResource(R.string.surface_hard)
                        CourtSurface.CLAY -> stringResource(R.string.surface_clay)
                        CourtSurface.GRASS -> stringResource(R.string.surface_grass)
                        CourtSurface.OTHER -> stringResource(R.string.surface_other)
                    }
                    FilterChip(
                        selected = surfaceFilter == s,
                        onClick = { surfaceFilter = if (surfaceFilter == s) null else s },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tennisColors.tennisGreen,
                            selectedLabelColor = tennisColors.onTennisGreen,
                        ),
                    )
                }
                MatchResult.entries.forEach { r ->
                    val label = when (r) {
                        MatchResult.WON -> stringResource(R.string.result_won)
                        MatchResult.LOST -> stringResource(R.string.result_lost)
                        MatchResult.TIED -> stringResource(R.string.result_tied)
                        MatchResult.INCOMPLETE -> stringResource(R.string.result_incomplete)
                    }
                    FilterChip(
                        selected = resultFilter == r,
                        onClick = { resultFilter = if (resultFilter == r) null else r },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tennisColors.tennisGreen,
                            selectedLabelColor = tennisColors.onTennisGreen,
                        ),
                    )
                }
                MatchFormat.entries.forEach { f ->
                    val label = if (f == MatchFormat.SINGLES) stringResource(R.string.format_singles) else stringResource(R.string.format_doubles)
                    FilterChip(
                        selected = formatFilter == f,
                        onClick = { formatFilter = if (formatFilter == f) null else f },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tennisColors.tennisGreen,
                            selectedLabelColor = tennisColors.onTennisGreen,
                        ),
                    )
                }
                FilterChip(
                    selected = dateRange == DateRangeFilter.DAYS_7,
                    onClick = { dateRange = if (dateRange == DateRangeFilter.DAYS_7) DateRangeFilter.ALL else DateRangeFilter.DAYS_7 },
                    label = { Text("7d") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tennisColors.tennisGreen,
                        selectedLabelColor = tennisColors.onTennisGreen,
                    ),
                )
                FilterChip(
                    selected = dateRange == DateRangeFilter.DAYS_30,
                    onClick = { dateRange = if (dateRange == DateRangeFilter.DAYS_30) DateRangeFilter.ALL else DateRangeFilter.DAYS_30 },
                    label = { Text("30d") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tennisColors.tennisGreen,
                        selectedLabelColor = tennisColors.onTennisGreen,
                    ),
                )
            }

            when (matchesState) {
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
                    Text(matchesState.message, color = tennisColors.warning)
                }
                is UiState.Success -> {
                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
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
                                        imageVector = Icons.Rounded.SportsTennis,
                                        contentDescription = null,
                                        tint = tennisColors.textMuted,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.matches_empty_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.matches_empty_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tennisColors.textMuted,
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filtered, key = { it.id }) { match ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    MatchSummaryCard(
                                        match = match,
                                        userDisplayName = userDisplayName,
                                        onClick = { onMatchClick(match.id) },
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        TextButton(
                                            onClick = { onSetArchived(match.id, !match.archived) },
                                            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = if (match.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (match.archived) {
                                                    stringResource(R.string.matches_restore)
                                                } else {
                                                    stringResource(R.string.matches_archive)
                                                },
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                scope.launch { onDeleteMatch(match.id) }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = tennisColors.warning,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.matches_delete),
                                                color = tennisColors.warning,
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
