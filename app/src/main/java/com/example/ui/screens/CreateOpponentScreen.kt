package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.resolveTennisErrorResId
import com.example.data.model.FieldLimits
import com.example.data.model.Opponent
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.NationalityDropdownField
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditOpponentScreen(
    existingOpponent: Opponent?,
    onBack: () -> Unit,
    onSave: suspend (
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String?,
        notes: String?,
    ) -> Result<*>,
) {
    val tennisColors = LocalTennisColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val formKey = existingOpponent?.id ?: "new_opponent"

    var firstName by rememberSaveable(formKey) { mutableStateOf(existingOpponent?.firstName ?: "") }
    var lastName by rememberSaveable(formKey) { mutableStateOf(existingOpponent?.lastName ?: "") }
    var club by rememberSaveable(formKey) { mutableStateOf(existingOpponent?.club ?: "") }
    var nationality by rememberSaveable(formKey) { mutableStateOf(existingOpponent?.nationality) }
    var notes by rememberSaveable(formKey) { mutableStateOf(existingOpponent?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val requiredNamesError = stringResource(R.string.opponent_error_names)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingOpponent == null) {
                            stringResource(R.string.opponent_create_title)
                        } else {
                            stringResource(R.string.opponent_edit_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("opponent_form_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it.take(FieldLimits.PLAYER_FIRST_NAME); errorMsg = null },
                            label = { Text(stringResource(R.string.opponent_first_name)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("opponent_first_name_input"),
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it.take(FieldLimits.PLAYER_LAST_NAME); errorMsg = null },
                            label = { Text(stringResource(R.string.opponent_last_name)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("opponent_last_name_input"),
                        )
                        OutlinedTextField(
                            value = club,
                            onValueChange = { club = it.take(FieldLimits.CLUB) },
                            label = { Text(stringResource(R.string.opponent_club)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("opponent_club_input"),
                        )
                        NationalityDropdownField(
                            selectedCode = nationality,
                            onSelect = { nationality = it },
                            label = stringResource(R.string.opponent_nationality),
                            testTag = "opponent_nationality_dropdown",
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, tennisColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.opponent_notes_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it.take(FieldLimits.NOTES) },
                            placeholder = { Text(stringResource(R.string.opponent_notes_hint)) },
                            supportingText = {
                                Text(
                                    text = "${notes.length}/${FieldLimits.NOTES}",
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("opponent_notes_input"),
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = tennisColors.warning,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                ExpressiveButton(
                    onClick = {
                        if (firstName.isBlank()) {
                            errorMsg = requiredNamesError
                            return@ExpressiveButton
                        }
                        isSaving = true
                        scope.launch {
                            val result = onSave(
                                firstName.trim(),
                                lastName.trim(),
                                club.trim().ifBlank { null },
                                nationality,
                                notes.trim().ifBlank { null },
                            )
                            isSaving = false
                            result.onSuccess { onBack() }
                                .onFailure {
                                    val fallback = if (existingOpponent == null) {
                                        R.string.error_save_player
                                    } else {
                                        R.string.error_update_player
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
                        .testTag("save_opponent_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = tennisColors.onTennisGreen,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.opponent_save),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InlineCreateOpponentDialog(
    initialName: String = "",
    onDismiss: () -> Unit,
    onCreate: suspend (
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String?,
        notes: String?,
    ) -> Result<String>,
    onCreated: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parsedParts = remember(initialName) {
        val trimmed = initialName.trim()
        if (trimmed.isEmpty()) "" to ""
        else {
            val spaceIdx = trimmed.indexOf(' ')
            if (spaceIdx < 0) trimmed to ""
            else trimmed.substring(0, spaceIdx).trim() to trimmed.substring(spaceIdx + 1).trim()
        }
    }
    var firstName by rememberSaveable(initialName) { mutableStateOf(parsedParts.first) }
    var lastName by rememberSaveable(initialName) { mutableStateOf(parsedParts.second) }
    var club by rememberSaveable(initialName) { mutableStateOf("") }
    var nationality by rememberSaveable(initialName) { mutableStateOf<String?>(null) }
    var notes by rememberSaveable(initialName) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val requiredNamesError = stringResource(R.string.opponent_error_names)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, tennisColors.cardBorder),
            tonalElevation = 6.dp,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.opponent_create_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it.take(FieldLimits.PLAYER_FIRST_NAME); errorMsg = null },
                        label = { Text(stringResource(R.string.opponent_first_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("inline_opponent_first_name"),
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it.take(FieldLimits.PLAYER_LAST_NAME); errorMsg = null },
                        label = { Text(stringResource(R.string.opponent_last_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("inline_opponent_last_name"),
                    )
                    OutlinedTextField(
                        value = club,
                        onValueChange = { club = it.take(FieldLimits.CLUB) },
                        label = { Text(stringResource(R.string.opponent_club)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("inline_opponent_club"),
                    )
                    NationalityDropdownField(
                        selectedCode = nationality,
                        onSelect = { nationality = it },
                        label = stringResource(R.string.opponent_nationality),
                        testTag = "inline_opponent_nationality_dropdown",
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(FieldLimits.NOTES) },
                        label = { Text(stringResource(R.string.opponent_notes_title)) },
                        placeholder = { Text(stringResource(R.string.opponent_notes_hint)) },
                        supportingText = {
                            Text(
                                text = "${notes.length}/${FieldLimits.NOTES}",
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("inline_opponent_notes"),
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg ?: "",
                            color = tennisColors.warning,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveTextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                        modifier = Modifier.testTag("inline_opponent_cancel"),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ExpressiveButton(
                        onClick = {
                            if (firstName.isBlank()) {
                                errorMsg = requiredNamesError
                                return@ExpressiveButton
                            }
                            isSaving = true
                            scope.launch {
                                val res = onCreate(
                                    firstName.trim(),
                                    lastName.trim(),
                                    club.trim().ifBlank { null },
                                    nationality,
                                    notes.trim().ifBlank { null },
                                )
                                isSaving = false
                                res.onSuccess { newId -> onCreated(newId) }
                                    .onFailure {
                                        errorMsg = context.getString(resolveTennisErrorResId(it, R.string.error_save_player))
                                    }
                            }
                        },
                        enabled = !isSaving,
                        restingRadius = 18.dp,
                        pressedRadius = 12.dp,
                        modifier = Modifier.testTag("inline_opponent_save"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = tennisColors.onTennisGreen,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(stringResource(R.string.opponent_save), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
