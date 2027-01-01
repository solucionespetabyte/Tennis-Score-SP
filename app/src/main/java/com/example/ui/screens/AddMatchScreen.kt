package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.resolveTennisErrorResId
import com.example.data.model.CourtSurface
import com.example.data.model.FieldLimits
import com.example.data.model.MAX_POINTS_PER_SET
import com.example.data.model.MAX_SETS_PER_MATCH
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.Opponent
import com.example.data.model.TennisAnalytics
import com.example.data.model.formatFirstAndLastInitial
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveChipButton
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveOutlinedButton
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.NationalityFlagBadge
import com.example.ui.components.RatingPickerRow
import com.example.ui.components.ResultBadge
import com.example.ui.components.expressiveEffectSpring
import com.example.ui.components.expressivePress
import com.example.ui.components.formatMatchDate
import com.example.ui.components.formatMatchTime
import com.example.ui.components.rememberAppLocale
import com.example.ui.components.rememberExpressiveShape
import com.example.ui.theme.LocalTennisColors
import java.text.Normalizer
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class InlineTarget { OPPONENT_1, TEAMMATE, OPPONENT_2 }

private val MatchSetsListSaver = listSaver<SnapshotStateList<MatchSetItem>, Long>(
    save = { sets ->
        sets.flatMap { listOf(it.setNumber, it.userGames, it.opponentGames) }
    },
    restore = { flat ->
        mutableStateListOf<MatchSetItem>().apply {
            flat.chunked(3).forEach { chunk ->
                if (chunk.size == 3) {
                    add(
                        MatchSetItem(
                            setNumber = chunk[0],
                            userGames = chunk[1].coerceIn(0L, MAX_POINTS_PER_SET),
                            opponentGames = chunk[2].coerceIn(0L, MAX_POINTS_PER_SET),
                        )
                    )
                }
            }
            if (isEmpty()) {
                add(MatchSetItem(setNumber = 1L, userGames = 0L, opponentGames = 0L))
            }
        }
    },
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditMatchScreen(
    existingMatch: MatchRecord?,
    defaultSurface: CourtSurface = CourtSurface.HARD,
    opponents: List<Opponent>,
    userDisplayName: String,
    onBack: () -> Unit,
    onCreateOpponentInline: suspend (
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String?,
        notes: String?,
    ) -> Result<String>,
    onSaveMatch: suspend (
        opponentId: String,
        opponentName: String,
        opponentClub: String?,
        teammateId: String?,
        teammateName: String?,
        opponent2Id: String?,
        opponent2Name: String?,
        format: MatchFormat,
        surface: CourtSurface,
        matchDateMillis: Long,
        durationMinutes: Long,
        location: String?,
        result: MatchResult,
        decidedByTieBreak: Boolean,
        sets: List<MatchSetItem>,
        notes: String?,
        rating: Long?,
    ) -> Result<*>,
) {
    val tennisColors = LocalTennisColors.current
    val context = LocalContext.current
    val appLocale = rememberAppLocale()
    val scope = rememberCoroutineScope()
    val formKey = existingMatch?.id ?: "new_match"

    val initialFormat = existingMatch?.formatEnum ?: MatchFormat.SINGLES
    val initialOpponentId = existingMatch?.opponentId ?: ""
    val initialTeammateId = existingMatch?.teammateId ?: ""
    val initialOpponent2Id = existingMatch?.opponent2Id ?: ""
    val initialSets = remember(existingMatch) {
        if (existingMatch != null && existingMatch.sets.isNotEmpty()) {
            existingMatch.sets
                .sortedBy { it.setNumber }
                .take(MAX_SETS_PER_MATCH)
                .mapIndexed { idx, s ->
                    s.copy(
                        setNumber = (idx + 1).toLong(),
                        userGames = s.userGames.coerceIn(0L, MAX_POINTS_PER_SET),
                        opponentGames = s.opponentGames.coerceIn(0L, MAX_POINTS_PER_SET),
                    )
                }
        } else {
            listOf(MatchSetItem(setNumber = 1L, userGames = 0L, opponentGames = 0L))
        }
    }
    val initialIncomplete = existingMatch?.resultEnum == MatchResult.INCOMPLETE
    val initialTieBreak = existingMatch?.decidedByTieBreak ?: false
    val initialSurface = rememberSaveable(formKey) {
        existingMatch?.surfaceEnum ?: defaultSurface
    }
    val initialMatchDateMillis = rememberSaveable(formKey) {
        existingMatch?.matchDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
    }
    val initialDurationPreset = existingMatch?.durationMinutes?.let { dur ->
        if (dur in listOf(30L, 60L, 90L, 120L)) dur else -1L
    } ?: 30L
    val initialCustomDuration = existingMatch?.durationMinutes?.let { dur ->
        if (dur in listOf(30L, 60L, 90L, 120L)) "" else dur.toString()
    } ?: ""
    val initialLocation = existingMatch?.location ?: ""
    val initialNotes = existingMatch?.notes ?: ""
    val initialRating = existingMatch?.rating

    var format by rememberSaveable(formKey) { mutableStateOf(initialFormat) }
    var selectedOpponentId by rememberSaveable(formKey) { mutableStateOf(initialOpponentId) }
    var selectedTeammateId by rememberSaveable(formKey) { mutableStateOf(initialTeammateId) }
    var selectedOpponent2Id by rememberSaveable(formKey) { mutableStateOf(initialOpponent2Id) }

    val sets = rememberSaveable(formKey, saver = MatchSetsListSaver) {
        mutableStateListOf<MatchSetItem>().apply {
            addAll(initialSets)
        }
    }

    var markIncomplete by rememberSaveable(formKey) { mutableStateOf(initialIncomplete) }
    var decidedByTieBreak by rememberSaveable(formKey) { mutableStateOf(initialTieBreak) }
    var surface by rememberSaveable(formKey) { mutableStateOf(initialSurface) }
    var matchDateMillis by rememberSaveable(formKey) { mutableStateOf(initialMatchDateMillis) }
    var durationPreset by rememberSaveable(formKey) { mutableStateOf(initialDurationPreset) }
    var customDurationText by rememberSaveable(formKey) { mutableStateOf(initialCustomDuration) }
    var location by rememberSaveable(formKey) { mutableStateOf(initialLocation) }
    var notes by rememberSaveable(formKey) { mutableStateOf(initialNotes) }
    var rating by rememberSaveable(formKey) { mutableStateOf(initialRating) }

    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    var inlineDialogTarget by rememberSaveable { mutableStateOf<InlineTarget?>(null) }
    var inlineInitialName by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val opp1 = opponents.find { it.id == selectedOpponentId }
    val teammate = opponents.find { it.id == selectedTeammateId }
    val opp2 = opponents.find { it.id == selectedOpponent2Id }

    val setsList = sets.toList()
    val autoResult = TennisAnalytics.determineResult(setsList, markIncomplete)
    val canSelectTieBreak = TennisAnalytics.canDecideByTieBreak(setsList, markIncomplete)

    val hasUnsavedChanges = !isSaving && (
        format != initialFormat ||
            selectedOpponentId != initialOpponentId ||
            selectedTeammateId != initialTeammateId ||
            selectedOpponent2Id != initialOpponent2Id ||
            setsList != initialSets ||
            markIncomplete != initialIncomplete ||
            decidedByTieBreak != initialTieBreak ||
            surface != initialSurface ||
            matchDateMillis != initialMatchDateMillis ||
            durationPreset != initialDurationPreset ||
            customDurationText != initialCustomDuration ||
            location != initialLocation ||
            notes != initialNotes ||
            rating != initialRating
        )

    val handleNavigateBack: () -> Unit = {
        if (hasUnsavedChanges && !showDiscardConfirm) {
            showDiscardConfirm = true
        } else if (!isSaving) {
            onBack()
        }
    }

    BackHandler(enabled = hasUnsavedChanges && !isSaving) {
        showDiscardConfirm = true
    }

    LaunchedEffect(canSelectTieBreak) {
        if (!canSelectTieBreak && decidedByTieBreak) {
            decidedByTieBreak = false
        }
    }

    val errOpponent = stringResource(R.string.match_validation_opponent)
    val errDoubles = stringResource(R.string.match_validation_doubles)
    val errDoublesDuplicate = stringResource(R.string.match_validation_doubles_duplicate)
    val errSets = stringResource(R.string.match_validation_sets)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingMatch == null) {
                            stringResource(R.string.match_add_title)
                        } else {
                            stringResource(R.string.match_edit_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleNavigateBack, modifier = Modifier.testTag("add_match_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Format Selector (Singles vs Doubles)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.match_format_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MatchFormat.entries.forEach { option ->
                            val selected = format == option
                            val label = if (option == MatchFormat.SINGLES) {
                                "${stringResource(R.string.format_singles)} (1v1)"
                            } else {
                                "${stringResource(R.string.format_doubles)} (2v2)"
                            }
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressed by interactionSource.collectIsPressedAsState()
                            val chipShape = rememberExpressiveShape(
                                pressed = pressed,
                                selected = selected,
                                restingRadius = 22.dp,
                                selectedRadius = 16.dp,
                                pressedRadius = 12.dp,
                            )
                            val bgColor by animateColorAsState(
                                targetValue = if (selected) tennisColors.tennisGreen else MaterialTheme.colorScheme.surface,
                                animationSpec = expressiveEffectSpring(),
                                label = "format_bg",
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (selected) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurface,
                                animationSpec = expressiveEffectSpring(),
                                label = "format_fg",
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) tennisColors.tennisGreen else tennisColors.cardBorder,
                                animationSpec = expressiveEffectSpring(),
                                label = "format_border",
                            )
                            Surface(
                                color = bgColor,
                                shape = chipShape,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .expressivePress(interactionSource, pressedScale = 0.96f)
                                    .clip(chipShape)
                                    .semantics { this.selected = selected }
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClickLabel = stringResource(R.string.cd_toggle_option, label),
                                    ) {
                                        format = option
                                        if (option == MatchFormat.DOUBLES) {
                                            if (selectedTeammateId == selectedOpponentId) {
                                                selectedTeammateId = ""
                                            }
                                            if (selectedOpponent2Id == selectedOpponentId || selectedOpponent2Id == selectedTeammateId) {
                                                selectedOpponent2Id = ""
                                            }
                                        }
                                        errorMsg = null
                                    }
                                    .testTag("format_${option.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = fgColor,
                                    )
                                }
                            }
                        }
                    }
                }

                // Player Selection
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (format == MatchFormat.SINGLES) {
                            PlayerSelectorRow(
                                label = stringResource(R.string.match_opponent_label),
                                selectedPlayer = opp1,
                                fallbackName = existingMatch?.opponentName,
                                players = opponents,
                                onSelect = { selectedOpponentId = it.id; errorMsg = null },
                                onCreateNew = { initialName ->
                                    inlineInitialName = initialName
                                    inlineDialogTarget = InlineTarget.OPPONENT_1
                                },
                                testTag = "select_opponent_1",
                            )
                        } else {
                            val roleTeammate = stringResource(R.string.match_player_role_teammate)
                            val roleOpp1 = stringResource(R.string.match_player_role_opp1)
                            val roleOpp2 = stringResource(R.string.match_player_role_opp2)

                            val teammateAssignedOthers = remember(selectedOpponentId, selectedOpponent2Id, roleOpp1, roleOpp2) {
                                buildMap {
                                    if (selectedOpponentId.isNotBlank()) put(selectedOpponentId, roleOpp1)
                                    if (selectedOpponent2Id.isNotBlank()) put(selectedOpponent2Id, roleOpp2)
                                }
                            }
                            val opp1AssignedOthers = remember(selectedTeammateId, selectedOpponent2Id, roleTeammate, roleOpp2) {
                                buildMap {
                                    if (selectedTeammateId.isNotBlank()) put(selectedTeammateId, roleTeammate)
                                    if (selectedOpponent2Id.isNotBlank()) put(selectedOpponent2Id, roleOpp2)
                                }
                            }
                            val opp2AssignedOthers = remember(selectedTeammateId, selectedOpponentId, roleTeammate, roleOpp1) {
                                buildMap {
                                    if (selectedTeammateId.isNotBlank()) put(selectedTeammateId, roleTeammate)
                                    if (selectedOpponentId.isNotBlank()) put(selectedOpponentId, roleOpp1)
                                }
                            }

                            PlayerSelectorRow(
                                label = stringResource(R.string.match_teammate_label),
                                selectedPlayer = teammate,
                                fallbackName = existingMatch?.teammateName,
                                players = opponents,
                                assignedRoleByPlayerId = teammateAssignedOthers,
                                onSelect = { selectedTeammateId = it.id; errorMsg = null },
                                onCreateNew = { initialName ->
                                    inlineInitialName = initialName
                                    inlineDialogTarget = InlineTarget.TEAMMATE
                                },
                                testTag = "select_teammate",
                            )
                            PlayerSelectorRow(
                                label = stringResource(R.string.match_opponent1_label),
                                selectedPlayer = opp1,
                                fallbackName = existingMatch?.opponentName,
                                players = opponents,
                                assignedRoleByPlayerId = opp1AssignedOthers,
                                onSelect = { selectedOpponentId = it.id; errorMsg = null },
                                onCreateNew = { initialName ->
                                    inlineInitialName = initialName
                                    inlineDialogTarget = InlineTarget.OPPONENT_1
                                },
                                testTag = "select_opponent_1",
                            )
                            PlayerSelectorRow(
                                label = stringResource(R.string.match_opponent2_label),
                                selectedPlayer = opp2,
                                fallbackName = existingMatch?.opponent2Name,
                                players = opponents,
                                assignedRoleByPlayerId = opp2AssignedOthers,
                                onSelect = { selectedOpponent2Id = it.id; errorMsg = null },
                                onCreateNew = { initialName ->
                                    inlineInitialName = initialName
                                    inlineDialogTarget = InlineTarget.OPPONENT_2
                                },
                                testTag = "select_opponent_2",
                            )

                            // Live Doubles FirstName L. preview
                            val youShort = formatFirstAndLastInitial(userDisplayName, fallback = stringResource(R.string.match_you))
                            val tShort = formatFirstAndLastInitial(teammate?.fullName.orEmpty(), fallback = "?")
                            val o1Short = formatFirstAndLastInitial(opp1?.fullName.orEmpty(), fallback = "?")
                            val o2Short = formatFirstAndLastInitial(opp2?.fullName.orEmpty(), fallback = "?")
                            Surface(
                                color = tennisColors.tennisGreenSoft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "$youShort / $tShort vs $o1Short / $o2Short",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // Dynamic Set Builder
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.match_sets_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = "${sets.size}/$MAX_SETS_PER_MATCH",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            ResultBadge(autoResult)
                        }

                        val emptySetIndices = sets.mapIndexedNotNull { idx, item ->
                            if (item.userGames == 0L && item.opponentGames == 0L) idx + 1 else null
                        }
                        LaunchedEffect(emptySetIndices) {
                            if (emptySetIndices.isEmpty() && attemptedSave) {
                                attemptedSave = false
                                errorMsg = null
                            }
                        }

                        sets.forEachIndexed { index, setItem ->
                            val isEmptySet = setItem.userGames == 0L && setItem.opponentGames == 0L
                            SetScoreStepperRow(
                                setNumber = index + 1,
                                userLabel = if (format == MatchFormat.DOUBLES) stringResource(R.string.match_team_you) else stringResource(R.string.match_you),
                                oppLabel = stringResource(R.string.match_opponent_short),
                                userGames = setItem.userGames,
                                oppGames = setItem.opponentGames,
                                canRemove = sets.size > 1,
                                showMissingScoreWarning = attemptedSave && isEmptySet,
                                onUserGamesChange = { newVal ->
                                    sets[index] = setItem.copy(userGames = newVal.coerceIn(0L, MAX_POINTS_PER_SET))
                                },
                                onOppGamesChange = { newVal ->
                                    sets[index] = setItem.copy(opponentGames = newVal.coerceIn(0L, MAX_POINTS_PER_SET))
                                },
                                onRemove = {
                                    if (sets.size > 1) sets.removeAt(index)
                                },
                            )
                        }

                        val canAddSet = sets.size < MAX_SETS_PER_MATCH
                        ExpressiveOutlinedButton(
                            onClick = {
                                if (sets.size < MAX_SETS_PER_MATCH) {
                                    sets.add(MatchSetItem(setNumber = (sets.size + 1).toLong(), userGames = 0L, opponentGames = 0L))
                                }
                            },
                            enabled = canAddSet,
                            restingRadius = 20.dp,
                            pressedRadius = 12.dp,
                            border = BorderStroke(
                                1.dp,
                                if (canAddSet) tennisColors.cardBorder else tennisColors.cardBorder.copy(alpha = 0.5f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (canAddSet) 0.45f else 0.2f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                disabledContentColor = tennisColors.textMuted,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("add_set_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (canAddSet) {
                                    stringResource(R.string.match_add_set)
                                } else {
                                    stringResource(R.string.match_sets_max_reached)
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = stringResource(R.string.match_sets_limit_hint),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Tie-break win/loss toggle button (disabled when 6-6, tied, or incomplete)
                        val tbActive = decidedByTieBreak && canSelectTieBreak
                        val tbInteraction = remember { MutableInteractionSource() }
                        val tbPressed by tbInteraction.collectIsPressedAsState()
                        val tbShape = rememberExpressiveShape(
                            pressed = tbPressed && canSelectTieBreak,
                            selected = tbActive,
                            restingRadius = 20.dp,
                            selectedRadius = 16.dp,
                            pressedRadius = 12.dp,
                        )
                        val tbTargetBg = when {
                            !canSelectTieBreak -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            !tbActive -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            autoResult == MatchResult.LOST -> tennisColors.warningSoft
                            autoResult == MatchResult.WON -> tennisColors.successSoft
                            else -> tennisColors.tennisGreenSoft
                        }
                        val tbTargetFg = when {
                            !canSelectTieBreak -> tennisColors.textMuted
                            !tbActive -> MaterialTheme.colorScheme.onSurface
                            autoResult == MatchResult.LOST -> tennisColors.warning
                            autoResult == MatchResult.WON -> tennisColors.success
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val tbTargetBorder = when {
                            !canSelectTieBreak -> tennisColors.cardBorder.copy(alpha = 0.6f)
                            !tbActive -> tennisColors.cardBorder
                            autoResult == MatchResult.LOST -> tennisColors.warning
                            autoResult == MatchResult.WON -> tennisColors.success
                            else -> tennisColors.tennisGreen
                        }
                        val tbBg by animateColorAsState(tbTargetBg, expressiveEffectSpring(), label = "tb_bg")
                        val tbFg by animateColorAsState(tbTargetFg, expressiveEffectSpring(), label = "tb_fg")
                        val tbBorder by animateColorAsState(tbTargetBorder, expressiveEffectSpring(), label = "tb_border")
                        val tbTitle = when {
                            !tbActive -> stringResource(R.string.match_tiebreak_toggle)
                            autoResult == MatchResult.LOST -> stringResource(R.string.match_tiebreak_lost)
                            autoResult == MatchResult.WON -> stringResource(R.string.match_tiebreak_won)
                            else -> stringResource(R.string.match_tiebreak_toggle)
                        }

                        Surface(
                            color = tbBg,
                            shape = tbShape,
                            border = BorderStroke(if (tbActive) 1.5.dp else 1.dp, tbBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (canSelectTieBreak) 1f else 0.55f)
                                .expressivePress(tbInteraction, pressedScale = if (canSelectTieBreak) 0.97f else 1f)
                                .clip(tbShape)
                                .semantics { this.selected = tbActive }
                                .clickable(
                                    enabled = canSelectTieBreak,
                                    interactionSource = tbInteraction,
                                    indication = null,
                                    role = Role.Checkbox,
                                    onClickLabel = stringResource(R.string.cd_toggle_tiebreak),
                                ) {
                                    decidedByTieBreak = !decidedByTieBreak
                                }
                                .testTag("tie_break_toggle_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = if (tbActive) tbFg else MaterialTheme.colorScheme.surface,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = if (tbActive) MaterialTheme.colorScheme.surface else tennisColors.textMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tbTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tbFg,
                                    )
                                    Text(
                                        text = if (canSelectTieBreak) {
                                            stringResource(R.string.match_tiebreak_hint)
                                        } else {
                                            stringResource(R.string.match_tiebreak_disabled_hint)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (tbActive) tbFg.copy(alpha = 0.85f) else tennisColors.textMuted,
                                    )
                                }
                                if (tbActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = tbFg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.match_status_incomplete),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Switch(
                                checked = markIncomplete,
                                onCheckedChange = { checked ->
                                    markIncomplete = checked
                                    if (checked) decidedByTieBreak = false
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = tennisColors.onTennisGreen,
                                    checkedTrackColor = tennisColors.tennisGreen,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    uncheckedBorderColor = tennisColors.cardBorder,
                                ),
                                modifier = Modifier.testTag("incomplete_switch"),
                            )
                        }
                    }
                }

                // Match Context (Date, Surface, Duration, Location, Notes, Rating)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.match_context_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        // Date & Start Time Selectors
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExpressiveOutlinedButton(
                                onClick = { showDatePicker = true },
                                restingRadius = 18.dp,
                                pressedRadius = 12.dp,
                                border = BorderStroke(1.dp, tennisColors.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(54.dp)
                                    .testTag("match_date_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.match_date_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatMatchDate(matchDateMillis, appLocale),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            ExpressiveOutlinedButton(
                                onClick = { showTimePicker = true },
                                restingRadius = 18.dp,
                                pressedRadius = 12.dp,
                                border = BorderStroke(1.dp, tennisColors.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(54.dp)
                                    .testTag("match_time_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.match_time_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatMatchTime(matchDateMillis, appLocale),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Surface
                        Text(
                            text = stringResource(R.string.match_surface_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CourtSurface.entries.forEach { option ->
                                val label = when (option) {
                                    CourtSurface.HARD -> stringResource(R.string.surface_hard)
                                    CourtSurface.CLAY -> stringResource(R.string.surface_clay)
                                    CourtSurface.GRASS -> stringResource(R.string.surface_grass)
                                    CourtSurface.OTHER -> stringResource(R.string.surface_other)
                                }
                                ExpressiveChipButton(
                                    selected = surface == option,
                                    onClick = { surface = option },
                                    label = label,
                                )
                            }
                        }

                        // Duration Presets
                        Text(
                            text = stringResource(R.string.match_duration_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(30L, 60L, 90L, 120L).forEach { mins ->
                                ExpressiveChipButton(
                                    selected = durationPreset == mins,
                                    onClick = { durationPreset = mins },
                                    label = "${mins}m",
                                )
                            }
                            ExpressiveChipButton(
                                selected = durationPreset == -1L,
                                onClick = { durationPreset = -1L },
                                label = stringResource(R.string.match_duration_custom),
                            )
                        }

                        if (durationPreset == -1L) {
                            OutlinedTextField(
                                value = customDurationText,
                                onValueChange = { input ->
                                    customDurationText = input.filter { it.isDigit() }.take(FieldLimits.DURATION_MAX_DIGITS)
                                },
                                label = { Text(stringResource(R.string.match_duration_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it.take(FieldLimits.LOCATION) },
                            label = { Text(stringResource(R.string.match_location_label)) },
                            placeholder = { Text(stringResource(R.string.match_location_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it.take(FieldLimits.NOTES) },
                            label = { Text(stringResource(R.string.match_notes_label)) },
                            placeholder = { Text(stringResource(R.string.match_notes_hint)) },
                            supportingText = {
                                Text(
                                    text = "${notes.length}/${FieldLimits.NOTES}",
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("match_notes_input"),
                        )

                        Text(
                            text = stringResource(R.string.match_rating_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        RatingPickerRow(
                            selectedRating = rating,
                            onSelectRating = { rating = it },
                        )
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = tennisColors.warningSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            color = tennisColors.warning,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                ExpressiveButton(
                    onClick = {
                        val resolvedOpp1Name = opp1?.fullName ?: existingMatch?.opponentName.orEmpty()
                        if (selectedOpponentId.isBlank() || resolvedOpp1Name.isBlank()) {
                            errorMsg = errOpponent
                            return@ExpressiveButton
                        }
                        if (format == MatchFormat.DOUBLES) {
                            val tName = teammate?.fullName ?: existingMatch?.teammateName.orEmpty()
                            val o2Name = opp2?.fullName ?: existingMatch?.opponent2Name.orEmpty()
                            if (selectedTeammateId.isBlank() || selectedOpponent2Id.isBlank() || tName.isBlank() || o2Name.isBlank()) {
                                errorMsg = errDoubles
                                return@ExpressiveButton
                            }
                            if (listOf(selectedTeammateId, selectedOpponentId, selectedOpponent2Id).distinct().size != 3) {
                                errorMsg = errDoublesDuplicate
                                return@ExpressiveButton
                            }
                        }
                        if (sets.isEmpty()) {
                            errorMsg = errSets
                            return@ExpressiveButton
                        }
                        val emptySetNumbers = sets.mapIndexedNotNull { idx, item ->
                            if (item.userGames == 0L && item.opponentGames == 0L) idx + 1 else null
                        }
                        if (emptySetNumbers.isNotEmpty()) {
                            attemptedSave = true
                            errorMsg = if (emptySetNumbers.size == 1) {
                                context.getString(R.string.match_validation_empty_set_single, emptySetNumbers.first())
                            } else {
                                context.getString(
                                    R.string.match_validation_empty_set_multiple,
                                    emptySetNumbers.joinToString(", "),
                                )
                            }
                            return@ExpressiveButton
                        }
                        val finalDuration = if (durationPreset > 0L) {
                            durationPreset
                        } else {
                            (customDurationText.toLongOrNull() ?: 30L).coerceIn(1L, 600L)
                        }

                        isSaving = true
                        scope.launch {
                            val res = onSaveMatch(
                                selectedOpponentId,
                                resolvedOpp1Name,
                                if (opp1 != null) opp1.club else existingMatch?.opponentClub,
                                if (format == MatchFormat.DOUBLES) selectedTeammateId else null,
                                if (format == MatchFormat.DOUBLES) (teammate?.fullName ?: existingMatch?.teammateName) else null,
                                if (format == MatchFormat.DOUBLES) selectedOpponent2Id else null,
                                if (format == MatchFormat.DOUBLES) (opp2?.fullName ?: existingMatch?.opponent2Name) else null,
                                format,
                                surface,
                                matchDateMillis,
                                finalDuration,
                                location.trim().ifBlank { null },
                                autoResult,
                                decidedByTieBreak && canSelectTieBreak,
                                sets.toList(),
                                notes.trim().ifBlank { null },
                                rating,
                            )
                            isSaving = false
                            res.onSuccess { onBack() }
                                .onFailure {
                                    val fallback = if (existingMatch == null) {
                                        R.string.error_save_match
                                    } else {
                                        R.string.error_update_match
                                    }
                                    errorMsg = context.getString(resolveTennisErrorResId(it, fallback))
                                }
                        }
                    },
                    enabled = !isSaving,
                    restingRadius = 24.dp,
                    pressedRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_match_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = tennisColors.onTennisGreen,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.match_save_cta),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val localCal = remember(matchDateMillis) {
            Calendar.getInstance().apply { timeInMillis = matchDateMillis }
        }
        val initialUtcMillis = remember(matchDateMillis) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH),
                )
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val updatedLocal = Calendar.getInstance().apply {
                                timeInMillis = matchDateMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            matchDateMillis = updatedLocal.timeInMillis
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { showDatePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    todayContentColor = MaterialTheme.colorScheme.onSurface,
                    todayDateBorderColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }

    if (showTimePicker) {
        val currentCal = remember(matchDateMillis) {
            Calendar.getInstance().apply { timeInMillis = matchDateMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.match_time_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = {
                        val updatedLocal = Calendar.getInstance().apply {
                            timeInMillis = matchDateMillis
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        matchDateMillis = updatedLocal.timeInMillis
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { showTimePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    inlineDialogTarget?.let { target ->
        InlineCreateOpponentDialog(
            initialName = inlineInitialName,
            onDismiss = {
                inlineDialogTarget = null
                inlineInitialName = ""
            },
            onCreate = onCreateOpponentInline,
            onCreated = { newId ->
                when (target) {
                    InlineTarget.OPPONENT_1 -> selectedOpponentId = newId
                    InlineTarget.TEAMMATE -> selectedTeammateId = newId
                    InlineTarget.OPPONENT_2 -> selectedOpponent2Id = newId
                }
                inlineDialogTarget = null
                inlineInitialName = ""
            },
        )
    }

    if (showDiscardConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.match_discard_title),
            message = stringResource(R.string.match_discard_message),
            confirmLabel = stringResource(R.string.match_discard_confirm),
            dismissLabel = stringResource(R.string.match_discard_keep),
            isDestructive = true,
            onConfirm = {
                showDiscardConfirm = false
                onBack()
            },
            onDismiss = { showDiscardConfirm = false },
        )
    }
}

private fun normalizeSearchText(raw: String): String {
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return buildString(decomposed.length) {
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                append(ch.lowercaseChar())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSelectorRow(
    label: String,
    selectedPlayer: Opponent?,
    fallbackName: String?,
    players: List<Opponent>,
    assignedRoleByPlayerId: Map<String, String> = emptyMap(),
    onSelect: (Opponent) -> Unit,
    onCreateNew: (initialName: String) -> Unit,
    testTag: String,
) {
    val tennisColors = LocalTennisColors.current
    var showPickerSheet by rememberSaveable(testTag) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(testTag) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            ExpressiveTextButton(
                onClick = { onCreateNew("") },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
            ) {
                Text(
                    text = stringResource(R.string.match_create_inline),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        val triggerInteraction = remember { MutableInteractionSource() }
        val triggerPressed by triggerInteraction.collectIsPressedAsState()
        val triggerShape = rememberExpressiveShape(
            pressed = triggerPressed,
            restingRadius = 16.dp,
            pressedRadius = 12.dp,
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = triggerShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .expressivePress(triggerInteraction, pressedScale = 0.98f)
                .clip(triggerShape)
                .clickable(
                    interactionSource = triggerInteraction,
                    indication = null,
                    role = Role.DropdownList,
                    onClickLabel = stringResource(R.string.cd_select_player_trigger, label),
                ) {
                    searchQuery = ""
                    showPickerSheet = true
                }
                .testTag(testTag),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val hasSelection = selectedPlayer != null || !fallbackName.isNullOrBlank()
                val placeholder = if (players.size >= 8) {
                    stringResource(R.string.match_select_or_search_player)
                } else {
                    stringResource(R.string.match_select_player)
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasSelection) {
                        NationalityFlagBadge(
                            countryCode = selectedPlayer?.nationality,
                            compact = true,
                            decorative = true,
                        )
                    }
                    Text(
                        text = selectedPlayer?.fullName ?: fallbackName ?: placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (hasSelection) FontWeight.Bold else FontWeight.Medium,
                        color = if (hasSelection) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            tennisColors.textMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (players.size >= 8) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = tennisColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val searchFocusRequester = remember { FocusRequester() }
        val sortedPlayers = remember(players) {
            players.sortedBy { normalizeSearchText(it.fullName) }
        }
        val filteredPlayers = remember(sortedPlayers, searchQuery) {
            val tokens = normalizeSearchText(searchQuery.trim())
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
            if (tokens.isEmpty()) {
                sortedPlayers
            } else {
                sortedPlayers.filter { player ->
                    val haystack = normalizeSearchText(
                        buildString {
                            append(player.fullName)
                            if (!player.club.isNullOrBlank()) {
                                append(' ')
                                append(player.club)
                            }
                        }
                    )
                    tokens.all { token -> haystack.contains(token) }
                }
            }
        }

        if (players.size >= 10) {
            LaunchedEffect(Unit) {
                delay(150)
                try {
                    searchFocusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveTextButton(
                        onClick = {
                            val prefill = searchQuery.trim()
                            showPickerSheet = false
                            onCreateNew(prefill)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) {
                        Text(
                            text = stringResource(R.string.match_create_inline),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Quick Search Bar (always ready for fast lookup, especially with 50+ players)
                if (players.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(FieldLimits.SEARCH_QUERY) },
                        placeholder = { Text(stringResource(R.string.match_player_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Search,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedBorderColor = tennisColors.cardBorder,
                            focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("${testTag}_search_input"),
                    )
                }

                if (filteredPlayers.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, tennisColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonSearch,
                                contentDescription = null,
                                tint = tennisColors.textMuted,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.match_player_no_results, searchQuery.trim())
                                } else {
                                    stringResource(R.string.players_empty_title)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            ExpressiveButton(
                                onClick = {
                                    val prefill = searchQuery.trim()
                                    showPickerSheet = false
                                    onCreateNew(prefill)
                                },
                                restingRadius = 18.dp,
                                pressedRadius = 12.dp,
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        stringResource(R.string.match_player_create_named, searchQuery.trim())
                                    } else {
                                        stringResource(R.string.match_create_inline)
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredPlayers, key = { it.id }) { player ->
                            val isSelected = selectedPlayer?.id == player.id
                            val otherRole = assignedRoleByPlayerId[player.id]
                            val rowEnabled = otherRole == null || isSelected
                            val rowInteraction = remember { MutableInteractionSource() }
                            val rowPressed by rowInteraction.collectIsPressedAsState()
                            val rowShape = rememberExpressiveShape(
                                pressed = rowPressed && rowEnabled,
                                selected = isSelected,
                                restingRadius = 18.dp,
                                selectedRadius = 14.dp,
                                pressedRadius = 11.dp,
                            )
                            Surface(
                                color = when {
                                    isSelected -> tennisColors.tennisGreenSoft
                                    !rowEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                shape = rowShape,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) tennisColors.tennisGreen else tennisColors.cardBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (rowEnabled) 1f else 0.48f)
                                    .minimumInteractiveComponentSize()
                                    .expressivePress(rowInteraction, pressedScale = if (rowEnabled) 0.98f else 1f)
                                    .clip(rowShape)
                                    .semantics { this.selected = isSelected }
                                    .clickable(
                                        enabled = rowEnabled,
                                        interactionSource = rowInteraction,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClickLabel = stringResource(R.string.cd_toggle_option, player.fullName),
                                    ) {
                                        onSelect(player)
                                        showPickerSheet = false
                                    }
                                    .testTag("${testTag}_option_${player.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) tennisColors.tennisGreen else MaterialTheme.colorScheme.surface
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = player.initials,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) tennisColors.onTennisGreen else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            NationalityFlagBadge(
                                                countryCode = player.nationality,
                                                compact = true,
                                                decorative = true,
                                            )
                                            Text(
                                                text = player.fullName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val subtitle = player.club?.takeIf { it.isNotBlank() }
                                        if (!subtitle.isNullOrEmpty()) {
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tennisColors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (otherRole != null && !isSelected) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, tennisColors.cardBorder),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.match_player_already_selected, otherRole),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tennisColors.textMuted,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.match_player_selected),
                                            tint = tennisColors.success,
                                            modifier = Modifier.size(20.dp),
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

@Composable
private fun SetScoreStepperRow(
    setNumber: Int,
    userLabel: String,
    oppLabel: String,
    userGames: Long,
    oppGames: Long,
    canRemove: Boolean,
    showMissingScoreWarning: Boolean = false,
    onUserGamesChange: (Long) -> Unit,
    onOppGamesChange: (Long) -> Unit,
    onRemove: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val userLeading = userGames > oppGames
    val oppLeading = oppGames > userGames

    Surface(
        color = if (showMissingScoreWarning) {
            tennisColors.warningSoft.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (showMissingScoreWarning) 1.5.dp else 1.dp,
            color = if (showMissingScoreWarning) tennisColors.warning else tennisColors.cardBorder.copy(alpha = 0.65f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("set_card_$setNumber"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.match_set_n, setNumber),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (showMissingScoreWarning) {
                            tennisColors.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(vertical = if (canRemove) 0.dp else 4.dp),
                    )
                    if (showMissingScoreWarning) {
                        Surface(
                            color = tennisColors.warningSoft,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = stringResource(R.string.match_set_no_score_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tennisColors.warning,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("set_${setNumber}_warning_badge"),
                            )
                        }
                    }
                }
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_set_$setNumber"),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.match_remove_set),
                            tint = tennisColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            androidx.compose.material3.HorizontalDivider(
                color = tennisColors.cardBorder.copy(alpha = 0.55f),
            )

            ScoreboardTeamInputRow(
                label = userLabel,
                value = userGames,
                isLeading = userLeading,
                leadingColor = tennisColors.success,
                onDecrement = { onUserGamesChange(userGames - 1L) },
                onIncrement = { onUserGamesChange(userGames + 1L) },
                testTagPrefix = "set_${setNumber}_user",
            )

            ScoreboardTeamInputRow(
                label = oppLabel,
                value = oppGames,
                isLeading = oppLeading,
                leadingColor = tennisColors.warning,
                onDecrement = { onOppGamesChange(oppGames - 1L) },
                onIncrement = { onOppGamesChange(oppGames + 1L) },
                testTagPrefix = "set_${setNumber}_opp",
            )
        }
    }
}

@Composable
private fun ScoreboardTeamInputRow(
    label: String,
    value: Long,
    isLeading: Boolean,
    leadingColor: androidx.compose.ui.graphics.Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLeading) leadingColor else androidx.compose.ui.graphics.Color.Transparent
                    ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isLeading) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isLeading) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        GameStepper(
            label = label,
            value = value,
            valueColor = if (isLeading) leadingColor else MaterialTheme.colorScheme.onSurface,
            onDecrement = onDecrement,
            onIncrement = onIncrement,
            testTagPrefix = testTagPrefix,
        )
    }
}

@Composable
private fun GameStepper(
    label: String,
    value: Long,
    valueColor: androidx.compose.ui.graphics.Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String,
) {
    val tennisColors = LocalTennisColors.current
    val canDecrement = value > 0L
    val canIncrement = value < MAX_POINTS_PER_SET

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val decInteraction = remember { MutableInteractionSource() }
        val decPressed by decInteraction.collectIsPressedAsState()
        val decShape = rememberExpressiveShape(
            pressed = decPressed && canDecrement,
            restingRadius = 20.dp,
            pressedRadius = 11.dp,
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .alpha(if (canDecrement) 1f else 0.38f)
                .clip(CircleShape)
                .clickable(
                    enabled = canDecrement,
                    interactionSource = decInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.cd_decrease_games, label),
                    onClick = onDecrement,
                )
                .testTag("${testTagPrefix}_dec"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = decShape,
                border = BorderStroke(1.dp, tennisColors.cardBorder),
                modifier = Modifier
                    .size(40.dp)
                    .expressivePress(decInteraction, pressedScale = if (canDecrement) 0.88f else 1f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_games, label),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFeatureSettings = "tnum",
            ),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 38.dp)
                .padding(horizontal = 4.dp)
                .testTag("${testTagPrefix}_value"),
        )

        val incInteraction = remember { MutableInteractionSource() }
        val incPressed by incInteraction.collectIsPressedAsState()
        val incShape = rememberExpressiveShape(
            pressed = incPressed && canIncrement,
            restingRadius = 20.dp,
            pressedRadius = 11.dp,
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .alpha(if (canIncrement) 1f else 0.38f)
                .clip(CircleShape)
                .clickable(
                    enabled = canIncrement,
                    interactionSource = incInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.cd_increase_games, label),
                    onClick = onIncrement,
                )
                .testTag("${testTagPrefix}_inc"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = tennisColors.tennisGreen,
                shape = incShape,
                modifier = Modifier
                    .size(40.dp)
                    .expressivePress(incInteraction, pressedScale = if (canIncrement) 0.88f else 1f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_games, label),
                        tint = tennisColors.onTennisGreen,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
