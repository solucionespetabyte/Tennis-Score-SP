package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.UserProfile
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.launch

private enum class AboutModalType { PRIVACY, TERMS, SUPPORT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    avatarUrl: String?,
    currentTheme: AppTheme,
    currentLanguage: AppLanguage,
    currentDefaultSurface: CourtSurface,
    recentlyDeletedCount: Int,
    onBack: () -> Unit,
    onOpenRecentlyDeleted: () -> Unit,
    onSave: suspend (
        name: String,
        age: Long?,
        hand: DominantHand,
        language: AppLanguage,
        theme: AppTheme,
        defaultSurface: CourtSurface,
    ) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountAndData: suspend () -> Result<Unit>,
) {
    val tennisColors = LocalTennisColors.current
    val scope = rememberCoroutineScope()

    var name by remember(profile) { mutableStateOf(profile?.name?.ifBlank { fallbackName } ?: fallbackName) }
    var age by remember(profile) { mutableStateOf(profile?.age) }
    var hand by remember(profile) { mutableStateOf(profile?.handEnum ?: DominantHand.RIGHT) }
    var language by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var theme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var defaultSurface by remember(currentDefaultSurface) { mutableStateOf(currentDefaultSurface) }

    var showAgeDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var aboutModal by remember { mutableStateOf<AboutModalType?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val displayEmail = profile?.email?.takeIf { it.isNotBlank() } ?: fallbackEmail
    val initials = remember(name) {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().lowercaseChar()}"
            parts.size == 1 -> parts.first().take(2)
            else -> "TS"
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.profile_settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_settings_back")) {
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Centered Profile Hero
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .border(2.dp, tennisColors.cardBorder, CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF282A24)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = tennisColors.tennisGreen,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = name.trim().ifBlank { fallbackName },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    if (displayEmail.isNotBlank()) {
                        Text(
                            text = displayEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tennisColors.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // ACCOUNT
                SettingsSectionBlock(title = stringResource(R.string.profile_section_account)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.profile_name),
                                style = MaterialTheme.typography.labelLarge,
                                color = tennisColors.textMuted,
                            )
                            TextField(
                                value = name,
                                onValueChange = { name = it },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                            )
                        }

                        if (displayEmail.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.profile_email),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tennisColors.textMuted,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = displayEmail,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.profile_connected_sign_in),
                                style = MaterialTheme.typography.labelLarge,
                                color = tennisColors.textMuted,
                            )
                            Text(
                                text = stringResource(R.string.profile_connected_google),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // PROFILE DETAILS
                SettingsSectionBlock(title = stringResource(R.string.profile_section_details)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAgeDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("profile_age_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.profile_age_optional),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tennisColors.textMuted,
                                )
                                Text(
                                    text = age?.toString() ?: stringResource(R.string.profile_age_not_set),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tennisColors.textMuted,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.profile_hand),
                                style = MaterialTheme.typography.labelLarge,
                                color = tennisColors.textMuted,
                            )
                            SettingsSegmentedBar(
                                options = DominantHand.entries,
                                selected = hand,
                                labelFor = { option ->
                                    when (option) {
                                        DominantHand.RIGHT -> stringResource(R.string.hand_right)
                                        DominantHand.LEFT -> stringResource(R.string.hand_left)
                                        DominantHand.UNKNOWN -> stringResource(R.string.hand_unknown)
                                    }
                                },
                                onSelect = { hand = it },
                            )
                        }
                    }
                }

                // LANGUAGE
                SettingsSectionBlock(title = stringResource(R.string.profile_section_language)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSegmentedBar(
                            options = AppLanguage.entries,
                            selected = language,
                            labelFor = { option ->
                                when (option) {
                                    AppLanguage.SYSTEM -> stringResource(R.string.profile_lang_system)
                                    AppLanguage.EN -> stringResource(R.string.profile_lang_en)
                                    AppLanguage.ES -> stringResource(R.string.profile_lang_es)
                                }
                            },
                            onSelect = { language = it },
                        )
                        Text(
                            text = stringResource(R.string.profile_lang_helper),
                            style = MaterialTheme.typography.bodySmall,
                            color = tennisColors.textMuted,
                        )
                    }
                }

                // APPEARANCE
                SettingsSectionBlock(title = stringResource(R.string.profile_section_appearance)) {
                    SettingsSegmentedBar(
                        options = AppTheme.entries,
                        selected = theme,
                        labelFor = { option ->
                            when (option) {
                                AppTheme.SYSTEM -> stringResource(R.string.profile_theme_system)
                                AppTheme.LIGHT -> stringResource(R.string.profile_theme_light)
                                AppTheme.DARK -> stringResource(R.string.profile_theme_dark)
                            }
                        },
                        onSelect = { theme = it },
                    )
                }

                // MATCH DEFAULTS
                SettingsSectionBlock(title = stringResource(R.string.profile_section_match_defaults)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.profile_default_surface),
                            style = MaterialTheme.typography.labelLarge,
                            color = tennisColors.textMuted,
                        )
                        SettingsSegmentedBar(
                            options = CourtSurface.entries,
                            selected = defaultSurface,
                            labelFor = { option ->
                                when (option) {
                                    CourtSurface.HARD -> stringResource(R.string.surface_hard)
                                    CourtSurface.CLAY -> stringResource(R.string.surface_clay)
                                    CourtSurface.GRASS -> stringResource(R.string.surface_grass)
                                    CourtSurface.OTHER -> stringResource(R.string.surface_other)
                                }
                            },
                            onSelect = { defaultSurface = it },
                        )
                    }
                }

                // DATA
                SettingsSectionBlock(title = stringResource(R.string.profile_section_data)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenRecentlyDeleted)
                            .padding(vertical = 2.dp)
                            .testTag("recently_deleted_row"),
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
                                    text = stringResource(R.string.profile_recently_deleted),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (recentlyDeletedCount > 0) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = recentlyDeletedCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tennisColors.textMuted,
                            )
                        }
                        Text(
                            text = stringResource(R.string.profile_recently_deleted_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tennisColors.textMuted,
                        )
                    }
                }

                // ABOUT
                SettingsSectionBlock(title = stringResource(R.string.profile_section_about)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AboutLinkRow(
                            label = stringResource(R.string.profile_privacy_policy),
                            onClick = { aboutModal = AboutModalType.PRIVACY },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        AboutLinkRow(
                            label = stringResource(R.string.profile_terms_of_use),
                            onClick = { aboutModal = AboutModalType.TERMS },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        AboutLinkRow(
                            label = stringResource(R.string.profile_support),
                            onClick = { aboutModal = AboutModalType.SUPPORT },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tennisColors.textMuted,
                            )
                            Text(
                                text = stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tennisColors.textMuted,
                            )
                        }
                    }
                }

                // Actions
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            isSaving = true
                            scope.launch {
                                val cleanName = name.trim().ifBlank { fallbackName }
                                onSave(cleanName, age, hand, language, theme, defaultSurface)
                                isSaving = false
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tennisColors.tennisGreen,
                            contentColor = tennisColors.onTennisGreen,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_profile_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_save),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tennisColors.cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_sign_out),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteAccountConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tennisColors.warning.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = tennisColors.warning,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("delete_account_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_delete_account),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.profile_privacy_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = tennisColors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }

    if (showAgeDialog) {
        var ageInput by remember(age) { mutableStateOf(age?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showAgeDialog = false },
            title = { Text(stringResource(R.string.profile_age_optional), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = ageInput,
                    onValueChange = { input -> ageInput = input.filter { it.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.profile_age)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        age = ageInput.toLongOrNull()?.takeIf { it in 5L..120L }
                        showAgeDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAgeDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = { Text(stringResource(R.string.profile_delete_account), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.profile_delete_account_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountConfirm = false
                        scope.launch {
                            onDeleteAccountAndData().onSuccess { onSignOut() }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.warning),
                ) {
                    Text(stringResource(R.string.matches_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    aboutModal?.let { modal ->
        val (titleRes, bodyRes) = when (modal) {
            AboutModalType.PRIVACY -> R.string.profile_privacy_policy to R.string.profile_privacy_body
            AboutModalType.TERMS -> R.string.profile_terms_of_use to R.string.profile_terms_body
            AboutModalType.SUPPORT -> R.string.profile_support to R.string.profile_support_body
        }
        AlertDialog(
            onDismissRequest = { aboutModal = null },
            title = { Text(stringResource(titleRes), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(bodyRes)) },
            confirmButton = {
                TextButton(
                    onClick = { aboutModal = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(R.string.action_close), fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = tennisColors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, tennisColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun <T> SettingsSegmentedBar(
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(option) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else tennisColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutLinkRow(
    label: String,
    onClick: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = tennisColors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
