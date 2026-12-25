package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourtSurface
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.ui.components.ExpressiveChipButton
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.MatchSummaryCard
import com.example.ui.components.expressiveEffectSpring
import com.example.ui.components.expressivePress
import com.example.ui.components.rememberExpressiveShape
import com.example.ui.theme.LocalTennisColors
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

private enum class DateRangeFilter { ALL, DAYS_7, DAYS_30 }
private enum class MatchesSort { NEWEST, OLDEST, DURATION }
private enum class PendingMatchAction { ARCHIVE, UNARCHIVE, DELETE }

@Composable
fun MatchesScreen(
    matchesState: UiState<List<MatchRecord>>,
    userDisplayName: String,
    userNationality: String? = null,
    playerNationalities: Map<String, String?> = emptyMap(),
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
    var showLandscapeSearch by rememberSaveable { mutableStateOf(false) }
    var showLandscapeFilters by rememberSaveable { mutableStateOf(false) }
    var pendingMatchAction by remember { mutableStateOf<Pair<MatchRecord, PendingMatchAction>?>(null) }
    val activeFilterCount = listOfNotNull(
        surfaceFilter,
        resultFilter,
        formatFilter,
        dateRange.takeIf { it != DateRangeFilter.ALL },
    ).size

    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(allMatches, query, showArchived, surfaceFilter, resultFilter, formatFilter, dateRange, sortMode) {
        val q = query.trim()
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
                    m.opponentName.contains(q, ignoreCase = true) ||
                    (m.opponent2Name?.contains(q, ignoreCase = true) == true) ||
                    (m.teammateName?.contains(q, ignoreCase = true) == true) ||
                    (m.opponentClub?.contains(q, ignoreCase = true) == true) ||
                    (m.location?.contains(q, ignoreCase = true) == true) ||
                    (m.notes?.contains(q, ignoreCase = true) == true))
        }

        when (sortMode) {
            MatchesSort.NEWEST -> list.sortedByDescending { it.matchDateMillis }
            MatchesSort.OLDEST -> list.sortedBy { it.matchDateMillis }
            MatchesSort.DURATION -> list.sortedByDescending { it.durationMinutes }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isLandscapeCompact = maxWidth > maxHeight || maxHeight < 520.dp
        val containerMaxWidth = if (isLandscapeCompact) 720.dp else 600.dp

        Column(
            modifier = Modifier
                .widthIn(max = containerMaxWidth)
                .fillMaxWidth()
                .fillMaxHeight()
                .statusBarsPadding(),
        ) {
            if (isLandscapeCompact) {
                // Compact single-row landscape header with hide/show toggles for Search & Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.matches_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Compact inline Active / Archived pill
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 260.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            listOf(
                                false to stringResource(R.string.matches_tab_active),
                                true to stringResource(R.string.matches_tab_archived),
                            ).forEach { (archivedTab, label) ->
                                val isSelected = showArchived == archivedTab
                                val tabInteraction = remember { MutableInteractionSource() }
                                val tabPressed by tabInteraction.collectIsPressedAsState()
                                val tabShape = rememberExpressiveShape(
                                    pressed = tabPressed,
                                    selected = isSelected,
                                    restingRadius = 13.dp,
                                    selectedRadius = 12.dp,
                                    pressedRadius = 9.dp,
                                )
                                val tabBg by animateColorAsState(
                                    targetValue = if (isSelected) tennisColors.tennisGreen else Color.Transparent,
                                    animationSpec = expressiveEffectSpring(),
                                    label = "matches_land_tab_bg",
                                )
                                val tabFg by animateColorAsState(
                                    targetValue = if (isSelected) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = expressiveEffectSpring(),
                                    label = "matches_land_tab_fg",
                                )
                                Surface(
                                    color = tabBg,
                                    shape = tabShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .height(36.dp)
                                        .expressivePress(tabInteraction, pressedScale = 0.96f)
                                        .clip(tabShape)
                                        .semantics { selected = isSelected }
                                        .clickable(
                                            interactionSource = tabInteraction,
                                            indication = null,
                                            role = Role.Tab,
                                            onClickLabel = stringResource(R.string.cd_toggle_option, label),
                                        ) {
                                            showArchived = archivedTab
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = tabFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Search show/hide toggle button
                    val searchHighlighted = showLandscapeSearch || query.isNotBlank()
                    IconButton(
                        onClick = { showLandscapeSearch = !showLandscapeSearch },
                        modifier = Modifier.testTag("matches_landscape_search_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                color = if (searchHighlighted) tennisColors.tennisGreen else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(
                                            if (showLandscapeSearch) R.string.matches_search_hide else R.string.matches_search_show
                                        ),
                                        tint = if (searchHighlighted) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (query.isNotBlank() && !showLandscapeSearch) {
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

                    // Filters show/hide toggle button
                    val filtersHighlighted = showLandscapeFilters || activeFilterCount > 0
                    IconButton(
                        onClick = { showLandscapeFilters = !showLandscapeFilters },
                        modifier = Modifier.testTag("matches_landscape_filters_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                color = if (filtersHighlighted) tennisColors.tennisGreen else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = stringResource(
                                            if (showLandscapeFilters) R.string.matches_filters_hide else R.string.matches_filters_show
                                        ),
                                        tint = if (filtersHighlighted) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(tennisColors.warning),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = activeFilterCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    ExpressiveTextButton(
                        onClick = {
                            sortMode = when (sortMode) {
                                MatchesSort.NEWEST -> MatchesSort.OLDEST
                                MatchesSort.OLDEST -> MatchesSort.DURATION
                                MatchesSort.DURATION -> MatchesSort.NEWEST
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                    ) {
                        Text(
                            text = when (sortMode) {
                                MatchesSort.NEWEST -> stringResource(R.string.matches_sort_newest)
                                MatchesSort.OLDEST -> stringResource(R.string.matches_sort_oldest)
                                MatchesSort.DURATION -> stringResource(R.string.matches_sort_duration)
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                AnimatedVisibility(visible = showLandscapeSearch) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.matches_search_hint)) },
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
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 6.dp)
                            .testTag("matches_search_input"),
                    )
                }

                AnimatedVisibility(visible = showLandscapeFilters) {
                    MatchesFilterChipsRow(
                        surfaceFilter = surfaceFilter,
                        resultFilter = resultFilter,
                        formatFilter = formatFilter,
                        dateRange = dateRange,
                        horizontalPadding = 16.dp,
                        onClearAll = {
                            surfaceFilter = null
                            resultFilter = null
                            formatFilter = null
                            dateRange = DateRangeFilter.ALL
                        },
                        onSelectSurface = { surfaceFilter = if (surfaceFilter == it) null else it },
                        onSelectResult = { resultFilter = if (resultFilter == it) null else it },
                        onSelectFormat = { formatFilter = if (formatFilter == it) null else it },
                        onSelectDateRange = { dateRange = if (dateRange == it) DateRangeFilter.ALL else it },
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            } else {
                // Portrait layout (preserved)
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
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveTextButton(
                        onClick = {
                            sortMode = when (sortMode) {
                                MatchesSort.NEWEST -> MatchesSort.OLDEST
                                MatchesSort.OLDEST -> MatchesSort.DURATION
                                MatchesSort.DURATION -> MatchesSort.NEWEST
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                    ) {
                        Text(
                            text = when (sortMode) {
                                MatchesSort.NEWEST -> stringResource(R.string.matches_sort_newest)
                                MatchesSort.OLDEST -> stringResource(R.string.matches_sort_oldest)
                                MatchesSort.DURATION -> stringResource(R.string.matches_sort_duration)
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Expressive Pill Segmented Tabs (Active / Archived)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            false to stringResource(R.string.matches_tab_active),
                            true to stringResource(R.string.matches_tab_archived),
                        ).forEach { (archivedTab, label) ->
                            val isSelected = showArchived == archivedTab
                            val tabInteraction = remember { MutableInteractionSource() }
                            val tabPressed by tabInteraction.collectIsPressedAsState()
                            val tabShape = rememberExpressiveShape(
                                pressed = tabPressed,
                                selected = isSelected,
                                restingRadius = 16.dp,
                                selectedRadius = 14.dp,
                                pressedRadius = 10.dp,
                            )
                            val tabBg by animateColorAsState(
                                targetValue = if (isSelected) tennisColors.tennisGreen else Color.Transparent,
                                animationSpec = expressiveEffectSpring(),
                                label = "matches_tab_bg",
                            )
                            val tabFg by animateColorAsState(
                                targetValue = if (isSelected) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = expressiveEffectSpring(),
                                label = "matches_tab_fg",
                            )
                            Surface(
                                color = tabBg,
                                shape = tabShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(42.dp)
                                    .expressivePress(tabInteraction, pressedScale = 0.96f)
                                    .clip(tabShape)
                                    .semantics { selected = isSelected }
                                    .clickable(
                                        interactionSource = tabInteraction,
                                        indication = null,
                                        role = Role.Tab,
                                        onClickLabel = stringResource(R.string.cd_toggle_option, label),
                                    ) {
                                        showArchived = archivedTab
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = tabFg,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.matches_search_hint)) },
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
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("matches_search_input"),
                )

                MatchesFilterChipsRow(
                    surfaceFilter = surfaceFilter,
                    resultFilter = resultFilter,
                    formatFilter = formatFilter,
                    dateRange = dateRange,
                    horizontalPadding = 20.dp,
                    onClearAll = {
                        surfaceFilter = null
                        resultFilter = null
                        formatFilter = null
                        dateRange = DateRangeFilter.ALL
                    },
                    onSelectSurface = { surfaceFilter = if (surfaceFilter == it) null else it },
                    onSelectResult = { resultFilter = if (resultFilter == it) null else it },
                    onSelectFormat = { formatFilter = if (formatFilter == it) null else it },
                    onSelectDateRange = { dateRange = if (dateRange == it) DateRangeFilter.ALL else it },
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
                                imageVector = Icons.Rounded.SportsTennis,
                                contentDescription = null,
                                tint = tennisColors.warning,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = stringResource(matchesState.messageResId),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tennisColors.warning,
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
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
                                        userNationality = userNationality,
                                        playerNationalities = playerNationalities,
                                        onClick = { onMatchClick(match.id) },
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        ExpressiveTextButton(
                                            onClick = {
                                                pendingMatchAction = match to if (match.archived) {
                                                    PendingMatchAction.UNARCHIVE
                                                } else {
                                                    PendingMatchAction.ARCHIVE
                                                }
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            modifier = Modifier.testTag("match_archive_button_${match.id}"),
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
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
                                        ExpressiveTextButton(
                                            onClick = {
                                                pendingMatchAction = match to PendingMatchAction.DELETE
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = tennisColors.warning,
                                            ),
                                            modifier = Modifier.testTag("match_delete_button_${match.id}"),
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
                                                fontWeight = FontWeight.Bold,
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

    pendingMatchAction?.let { (match, action) ->
        val matchTitle = match.displayTitle(userDisplayName)
        val (title, message, isDestructive) = when (action) {
            PendingMatchAction.ARCHIVE -> Triple(
                stringResource(R.string.matches_archive),
                stringResource(R.string.matches_archive_confirm, matchTitle),
                false,
            )
            PendingMatchAction.UNARCHIVE -> Triple(
                stringResource(R.string.matches_restore),
                stringResource(R.string.matches_restore_confirm, matchTitle),
                false,
            )
            PendingMatchAction.DELETE -> Triple(
                stringResource(R.string.matches_delete),
                stringResource(R.string.matches_delete_confirm, matchTitle),
                true,
            )
        }
        ExpressiveConfirmDialog(
            title = title,
            message = message,
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = isDestructive,
            onConfirm = {
                pendingMatchAction = null
                when (action) {
                    PendingMatchAction.ARCHIVE -> onSetArchived(match.id, true)
                    PendingMatchAction.UNARCHIVE -> onSetArchived(match.id, false)
                    PendingMatchAction.DELETE -> scope.launch { onDeleteMatch(match.id) }
                }
            },
            onDismiss = { pendingMatchAction = null },
        )
    }
}

@Composable
private fun MatchesFilterChipsRow(
    surfaceFilter: CourtSurface?,
    resultFilter: MatchResult?,
    formatFilter: MatchFormat?,
    dateRange: DateRangeFilter,
    horizontalPadding: Dp,
    onClearAll: () -> Unit,
    onSelectSurface: (CourtSurface) -> Unit,
    onSelectResult: (MatchResult) -> Unit,
    onSelectFormat: (MatchFormat) -> Unit,
    onSelectDateRange: (DateRangeFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = surfaceFilter == null &&
        resultFilter == null &&
        formatFilter == null &&
        dateRange == DateRangeFilter.ALL

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveChipButton(
            selected = allSelected,
            onClick = onClearAll,
            label = stringResource(R.string.matches_filter_all),
            modifier = Modifier.testTag("matches_filter_all"),
        )
        CourtSurface.entries.forEach { surface ->
            val label = when (surface) {
                CourtSurface.HARD -> stringResource(R.string.surface_hard)
                CourtSurface.CLAY -> stringResource(R.string.surface_clay)
                CourtSurface.GRASS -> stringResource(R.string.surface_grass)
                CourtSurface.OTHER -> stringResource(R.string.surface_other)
            }
            ExpressiveChipButton(
                selected = surfaceFilter == surface,
                onClick = { onSelectSurface(surface) },
                label = label,
                modifier = Modifier.testTag("matches_filter_surface_${surface.name.lowercase()}"),
            )
        }
        MatchResult.entries.forEach { result ->
            val label = when (result) {
                MatchResult.WON -> stringResource(R.string.result_won)
                MatchResult.LOST -> stringResource(R.string.result_lost)
                MatchResult.TIED -> stringResource(R.string.result_tied)
                MatchResult.INCOMPLETE -> stringResource(R.string.result_incomplete)
            }
            ExpressiveChipButton(
                selected = resultFilter == result,
                onClick = { onSelectResult(result) },
                label = label,
                modifier = Modifier.testTag("matches_filter_result_${result.name.lowercase()}"),
            )
        }
        MatchFormat.entries.forEach { format ->
            val label = when (format) {
                MatchFormat.SINGLES -> stringResource(R.string.format_singles)
                MatchFormat.DOUBLES -> stringResource(R.string.format_doubles)
            }
            ExpressiveChipButton(
                selected = formatFilter == format,
                onClick = { onSelectFormat(format) },
                label = label,
                modifier = Modifier.testTag("matches_filter_format_${format.name.lowercase()}"),
            )
        }
        ExpressiveChipButton(
            selected = dateRange == DateRangeFilter.DAYS_7,
            onClick = { onSelectDateRange(DateRangeFilter.DAYS_7) },
            label = "7d",
            modifier = Modifier.testTag("matches_filter_7d"),
        )
        ExpressiveChipButton(
            selected = dateRange == DateRangeFilter.DAYS_30,
            onClick = { onSelectDateRange(DateRangeFilter.DAYS_30) },
            label = "30d",
            modifier = Modifier.testTag("matches_filter_30d"),
        )
    }
}

