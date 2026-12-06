package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DominantHand
import com.example.data.model.Opponent
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditOpponentScreen(
    existingOpponent: Opponent?,
    onBack: () -> Unit,
    onSave: suspend (
        firstName: String,
        lastName: String,
        club: String?,
        phone: String?,
        birthYear: Long?,
        hand: DominantHand,
        notes: String?,
    ) -> Result<*>,
) {
    val tennisColors = LocalTennisColors.current
    val scope = rememberCoroutineScope()

    var firstName by remember(existingOpponent) { mutableStateOf(existingOpponent?.firstName ?: "") }
    var lastName by remember(existingOpponent) { mutableStateOf(existingOpponent?.lastName ?: "") }
    var club by remember(existingOpponent) { mutableStateOf(existingOpponent?.club ?: "") }
    var phone by remember(existingOpponent) { mutableStateOf(existingOpponent?.phone ?: "") }
    var birthYear by remember(existingOpponent) { mutableStateOf(existingOpponent?.birthYear?.toString() ?: "") }
    var hand by remember(existingOpponent) { mutableStateOf(existingOpponent?.handEnum ?: DominantHand.RIGHT) }
    var notes by remember(existingOpponent) { mutableStateOf(existingOpponent?.notes ?: "") }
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
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.opponent_first_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("opponent_first_name_input"),
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.opponent_last_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("opponent_last_name_input"),
                )
                OutlinedTextField(
                    value = club,
                    onValueChange = { club = it },
                    label = { Text(stringResource(R.string.opponent_club)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("opponent_club_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.opponent_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = birthYear,
                    onValueChange = { input -> birthYear = input.filter { it.isDigit() }.take(4) },
                    label = { Text(stringResource(R.string.opponent_birth_year)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.opponent_playing_profile),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.opponent_primary_sport),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.opponent_dominant_hand),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DominantHand.entries.forEach { option ->
                        val label = when (option) {
                            DominantHand.RIGHT -> stringResource(R.string.hand_right)
                            DominantHand.LEFT -> stringResource(R.string.hand_left)
                            DominantHand.UNKNOWN -> stringResource(R.string.hand_unknown)
                        }
                        FilterChip(
                            selected = hand == option,
                            onClick = { hand = option },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tennisColors.tennisGreen,
                                selectedLabelColor = tennisColors.onTennisGreen,
                            ),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.opponent_notes_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text(stringResource(R.string.opponent_notes_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("opponent_notes_input"),
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = tennisColors.warning,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (firstName.isBlank()) {
                            errorMsg = requiredNamesError
                            return@Button
                        }
                        isSaving = true
                        scope.launch {
                            val parsedYear = birthYear.toLongOrNull()?.takeIf { it in 1920L..2030L }
                            val result = onSave(
                                firstName.trim(),
                                lastName.trim(),
                                club.trim().ifBlank { null },
                                phone.trim().ifBlank { null },
                                parsedYear,
                                hand,
                                notes.trim().ifBlank { null },
                            )
                            isSaving = false
                            result.onSuccess { onBack() }
                                .onFailure { errorMsg = it.localizedMessage }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tennisColors.tennisGreen,
                        contentColor = tennisColors.onTennisGreen,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineCreateOpponentDialog(
    initialName: String = "",
    onDismiss: () -> Unit,
    onCreate: suspend (firstName: String, lastName: String, club: String?, hand: DominantHand) -> Result<String>,
    onCreated: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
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
    var firstName by remember(initialName) { mutableStateOf(parsedParts.first) }
    var lastName by remember(initialName) { mutableStateOf(parsedParts.second) }
    var club by remember { mutableStateOf("") }
    var hand by remember { mutableStateOf(DominantHand.RIGHT) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val requiredNamesError = stringResource(R.string.opponent_error_names)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.opponent_create_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.opponent_first_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.opponent_last_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = club,
                    onValueChange = { club = it },
                    label = { Text(stringResource(R.string.opponent_club)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DominantHand.entries.forEach { option ->
                        val label = when (option) {
                            DominantHand.RIGHT -> stringResource(R.string.hand_right)
                            DominantHand.LEFT -> stringResource(R.string.hand_left)
                            DominantHand.UNKNOWN -> stringResource(R.string.hand_unknown)
                        }
                        FilterChip(
                            selected = hand == option,
                            onClick = { hand = option },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tennisColors.tennisGreen,
                                selectedLabelColor = tennisColors.onTennisGreen,
                            ),
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = tennisColors.warning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (firstName.isBlank()) {
                        errorMsg = requiredNamesError
                        return@Button
                    }
                    isSaving = true
                    scope.launch {
                        val res = onCreate(firstName.trim(), lastName.trim(), club.trim().ifBlank { null }, hand)
                        isSaving = false
                        res.onSuccess { newId -> onCreated(newId) }
                            .onFailure { errorMsg = it.localizedMessage }
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tennisColors.tennisGreen,
                    contentColor = tennisColors.onTennisGreen,
                ),
            ) {
                Text(stringResource(R.string.opponent_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
