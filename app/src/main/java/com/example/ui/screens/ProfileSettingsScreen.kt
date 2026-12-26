package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.auth.AccountDeletionOutcome
import com.example.auth.findActivity
import com.example.data.local.BackupExportBundle
import com.example.data.local.TennisBackupManager
import com.example.data.local.TennisBackupPayload
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.LightColorTheme
import com.example.data.model.UserProfile
import com.example.ui.components.ExpressiveButton
import com.example.ui.components.ExpressiveConfirmDialog
import com.example.ui.components.ExpressiveOutlinedButton
import com.example.ui.components.ExpressiveTextButton
import com.example.ui.components.NationalityDropdownField
import com.example.ui.components.expressiveEffectSpring
import com.example.ui.components.expressivePress
import com.example.ui.components.rememberExpressiveShape
import com.example.ui.theme.LightThemePalette
import com.example.ui.theme.LightThemePalettes
import com.example.ui.theme.LocalTennisColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PRIVACY_POLICY_URL = "https://solucionespetabyte.com/privacidad-tennisscoresp"
private const val DELETE_ACCOUNT_WEB_URL = "https://solucionespetabyte.com/privacidad-tennisscoresp/#delete"
private const val SUPPORT_EMAIL = "solucionespetabyte@gmail.com"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    avatarUrl: String?,
    currentTheme: AppTheme,
    currentLightColorTheme: LightColorTheme,
    currentLanguage: AppLanguage,
    currentDefaultSurface: CourtSurface,
    recentlyDeletedCount: Int,
    onBack: () -> Unit,
    onOpenRecentlyDeleted: () -> Unit,
    onSave: suspend (
        name: String,
        age: Long?,
        hand: DominantHand,
        nationality: String?,
        language: AppLanguage,
        theme: AppTheme,
        lightColorTheme: LightColorTheme,
        defaultSurface: CourtSurface,
    ) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountAndData: suspend () -> AccountDeletionOutcome,
    onReauthenticateAndDeleteAccount: suspend () -> AccountDeletionOutcome,
    onExportBackupJson: suspend () -> Result<BackupExportBundle>,
    onParseBackupJson: (String) -> Result<TennisBackupPayload>,
    onImportBackupPayload: suspend (TennisBackupPayload) -> Result<Unit>,
    onStatusMessage: (String) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deletionScope = (context.findActivity() as? ComponentActivity)?.lifecycleScope ?: scope
    val supportSubject = stringResource(R.string.profile_support_subject)
    val linkOpenError = stringResource(R.string.profile_link_open_error)
    val deleteCancelledMessage = stringResource(R.string.profile_delete_reauth_cancelled)

    var name by remember(profile) { mutableStateOf(profile?.name?.ifBlank { fallbackName } ?: fallbackName) }
    var age by remember(profile) { mutableStateOf(profile?.age) }
    var hand by remember(profile) { mutableStateOf(profile?.handEnum ?: DominantHand.RIGHT) }
    var nationality by remember(profile) { mutableStateOf(profile?.nationality) }
    var language by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var theme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var lightColorTheme by remember(currentLightColorTheme) { mutableStateOf(currentLightColorTheme) }
    var defaultSurface by remember(currentDefaultSurface) { mutableStateOf(currentDefaultSurface) }

    var showAgeDialog by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showReauthRequiredDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var pendingImportPayload by remember { mutableStateOf<TennisBackupPayload?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isBackupBusy by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
        scope.launch {
            try {
                val bundle = onExportBackupJson().getOrThrow()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(bundle.json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
                onStatusMessage(
                    context.getString(R.string.backup_export_success, bundle.playerCount, bundle.matchCount)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onStatusMessage(context.getString(R.string.backup_export_error))
            } finally {
                isBackupBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBackupBusy = true
        scope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val buffer = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var totalBytes = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            require(totalBytes <= TennisBackupManager.MAX_BACKUP_FILE_BYTES) {
                                "Backup file exceeds maximum allowed size"
                            }
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    } ?: error("Cannot read backup file")
                }
                val payload = onParseBackupJson(rawJson).getOrThrow()
                pendingImportPayload = payload
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onStatusMessage(context.getString(R.string.backup_import_error))
            } finally {
                isBackupBusy = false
            }
        }
    }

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
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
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
                                .clip(RoundedCornerShape(28.dp))
                                .background(tennisColors.tennisGreen),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = tennisColors.onTennisGreen,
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
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = displayEmail,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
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
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.profile_connected_google),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // PROFILE DETAILS
                SettingsSectionBlock(title = stringResource(R.string.profile_section_details)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val ageInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .expressivePress(ageInteraction, pressedScale = 0.98f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = ageInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.cd_edit_age),
                                ) {
                                    showAgeDialog = true
                                }
                                .padding(vertical = 4.dp)
                                .testTag("profile_age_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.profile_age_optional),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = age?.toString() ?: stringResource(R.string.profile_age_not_set),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tennisColors.textMuted,
                            )
                        }

                        NationalityDropdownField(
                            selectedCode = nationality,
                            onSelect = { nationality = it },
                            label = stringResource(R.string.profile_nationality),
                            testTag = "profile_nationality_dropdown",
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.profile_hand),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.profile_light_theme_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LightColorThemeSelector(
                                palettes = LightThemePalettes,
                                selected = lightColorTheme,
                                enabled = theme != AppTheme.DARK,
                                onSelect = { lightColorTheme = it },
                            )
                            Text(
                                text = stringResource(R.string.profile_light_theme_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = tennisColors.textMuted,
                            )
                        }
                    }
                }

                // MATCH DEFAULTS
                SettingsSectionBlock(title = stringResource(R.string.profile_section_match_defaults)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.profile_default_surface),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val deletedInteraction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePress(deletedInteraction, pressedScale = 0.98f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = deletedInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.cd_open_recently_deleted),
                                onClick = onOpenRecentlyDeleted,
                            )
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
                                    fontWeight = FontWeight.Bold,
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
                            modifier = Modifier.testTag("privacy_policy_row"),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onStatusMessage(linkOpenError)
                                }
                            },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        AboutLinkRow(
                            label = stringResource(R.string.profile_delete_account_web),
                            modifier = Modifier.testTag("delete_account_web_row"),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DELETE_ACCOUNT_WEB_URL))
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onStatusMessage(linkOpenError)
                                }
                            },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        AboutLinkRow(
                            label = stringResource(R.string.profile_terms_of_use),
                            modifier = Modifier.testTag("terms_of_use_row"),
                            onClick = { showTermsDialog = true },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        AboutLinkRow(
                            label = stringResource(R.string.profile_support),
                            modifier = Modifier.testTag("support_row"),
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, supportSubject)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onStatusMessage(linkOpenError)
                                }
                            },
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

                // DATA BACKUP (JSON)
                SettingsSectionBlock(title = stringResource(R.string.profile_section_backup)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BackupActionRow(
                            title = stringResource(R.string.profile_export_json),
                            subtitle = stringResource(R.string.profile_export_json_subtitle),
                            icon = Icons.Rounded.Upload,
                            enabled = !isBackupBusy,
                            modifier = Modifier.testTag("export_json_row"),
                            onClick = {
                                val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                exportLauncher.launch("TennisScoreSP_backup_$dateStamp.json")
                            },
                        )
                        HorizontalDivider(color = tennisColors.cardBorder)
                        BackupActionRow(
                            title = stringResource(R.string.profile_import_json),
                            subtitle = stringResource(R.string.profile_import_json_subtitle),
                            icon = Icons.Rounded.Download,
                            enabled = !isBackupBusy,
                            modifier = Modifier.testTag("import_json_row"),
                            onClick = {
                                importLauncher.launch(
                                    arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")
                                )
                            },
                        )
                    }
                }

                // Actions
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveButton(
                        onClick = {
                            if (isSaving) return@ExpressiveButton
                            isSaving = true
                            scope.launch {
                                val cleanName = name.trim().ifBlank { fallbackName }
                                onSave(cleanName, age, hand, nationality, language, theme, lightColorTheme, defaultSurface)
                                isSaving = false
                            }
                        },
                        enabled = !isSaving,
                        restingRadius = 24.dp,
                        pressedRadius = 14.dp,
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

                    ExpressiveOutlinedButton(
                        onClick = onSignOut,
                        restingRadius = 24.dp,
                        pressedRadius = 14.dp,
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
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    ExpressiveOutlinedButton(
                        onClick = { showDeleteAccountConfirm = true },
                        enabled = !isDeletingAccount && !isSaving,
                        restingRadius = 24.dp,
                        pressedRadius = 14.dp,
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
                        if (isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = tennisColors.warning,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.profile_deleting_account),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.profile_delete_account),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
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
            shape = RoundedCornerShape(28.dp),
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
                ExpressiveTextButton(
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
                ExpressiveTextButton(
                    onClick = { showAgeDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteAccountConfirm) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.profile_delete_account),
            message = stringResource(R.string.profile_delete_account_confirm),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = true,
            onConfirm = {
                showDeleteAccountConfirm = false
                if (isDeletingAccount) return@ExpressiveConfirmDialog
                isDeletingAccount = true
                deletionScope.launch {
                    when (val outcome = onDeleteAccountAndData()) {
                        AccountDeletionOutcome.Deleted -> {
                            isDeletingAccount = false
                            onSignOut()
                        }
                        AccountDeletionOutcome.ReauthRequired -> {
                            isDeletingAccount = false
                            showReauthRequiredDialog = true
                        }
                        AccountDeletionOutcome.Cancelled -> {
                            isDeletingAccount = false
                            onStatusMessage(deleteCancelledMessage)
                        }
                        is AccountDeletionOutcome.Error -> {
                            isDeletingAccount = false
                            onStatusMessage(outcome.message)
                        }
                    }
                }
            },
            onDismiss = { showDeleteAccountConfirm = false },
        )
    }

    if (showReauthRequiredDialog) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.profile_delete_reauth_title),
            message = stringResource(R.string.profile_delete_reauth_message),
            confirmLabel = stringResource(R.string.profile_delete_reauth_cta),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                showReauthRequiredDialog = false
                if (isDeletingAccount) return@ExpressiveConfirmDialog
                isDeletingAccount = true
                deletionScope.launch {
                    when (val outcome = onReauthenticateAndDeleteAccount()) {
                        AccountDeletionOutcome.Deleted -> {
                            isDeletingAccount = false
                            onSignOut()
                        }
                        AccountDeletionOutcome.ReauthRequired -> {
                            isDeletingAccount = false
                            showReauthRequiredDialog = true
                        }
                        AccountDeletionOutcome.Cancelled -> {
                            isDeletingAccount = false
                            onStatusMessage(deleteCancelledMessage)
                        }
                        is AccountDeletionOutcome.Error -> {
                            isDeletingAccount = false
                            onStatusMessage(outcome.message)
                        }
                    }
                }
            },
            onDismiss = {
                showReauthRequiredDialog = false
                onStatusMessage(deleteCancelledMessage)
            },
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.profile_terms_of_use), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = stringResource(R.string.profile_terms_body),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = { showTermsDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(stringResource(R.string.action_close), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    pendingImportPayload?.let { payload ->
        ExpressiveConfirmDialog(
            title = stringResource(R.string.backup_import_confirm_title),
            message = stringResource(
                R.string.backup_import_confirm_message,
                payload.opponents.size,
                payload.matches.size,
            ),
            confirmLabel = stringResource(R.string.action_yes),
            dismissLabel = stringResource(R.string.action_no),
            isDestructive = false,
            onConfirm = {
                pendingImportPayload = null
                isBackupBusy = true
                scope.launch {
                    try {
                        onImportBackupPayload(payload).onSuccess {
                            onStatusMessage(
                                context.getString(
                                    R.string.backup_import_success,
                                    payload.opponents.size,
                                    payload.matches.size,
                                )
                            )
                        }
                    } finally {
                        isBackupBusy = false
                    }
                }
            },
            onDismiss = { pendingImportPayload = null },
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(26.dp),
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
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val segInteraction = remember { MutableInteractionSource() }
                val segPressed by segInteraction.collectIsPressedAsState()
                val segShape = rememberExpressiveShape(
                    pressed = segPressed,
                    selected = isSelected,
                    restingRadius = 14.dp,
                    selectedRadius = 12.dp,
                    pressedRadius = 9.dp,
                )
                val segBg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = expressiveEffectSpring(),
                    label = "seg_bg",
                )
                val segFg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = expressiveEffectSpring(),
                    label = "seg_fg",
                )
                val optionLabel = labelFor(option)
                Surface(
                    color = segBg,
                    shape = segShape,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .expressivePress(segInteraction, pressedScale = 0.95f)
                        .clip(segShape)
                        .semantics { this.selected = isSelected }
                        .clickable(
                            interactionSource = segInteraction,
                            indication = null,
                            role = Role.Tab,
                            onClickLabel = stringResource(R.string.cd_toggle_option, optionLabel),
                        ) {
                            onSelect(option)
                        },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = optionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = segFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LightColorThemeSelector(
    palettes: List<LightThemePalette>,
    selected: LightColorTheme,
    enabled: Boolean,
    onSelect: (LightColorTheme) -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        palettes.forEach { palette ->
            val isSelected = palette.id == selected
            val label = stringResource(palette.labelResId)
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val shape = rememberExpressiveShape(
                pressed = pressed,
                selected = isSelected,
                restingRadius = 16.dp,
                selectedRadius = 14.dp,
                pressedRadius = 10.dp,
            )
            Surface(
                color = if (isSelected && enabled) {
                    tennisColors.tennisGreenSoft
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.55f else 0.35f)
                },
                shape = shape,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected && enabled) tennisColors.tennisGreen else tennisColors.cardBorder,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .expressivePress(interactionSource, pressedScale = if (enabled) 0.96f else 1f)
                    .clip(shape)
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = true,
                        role = Role.RadioButton,
                        onClickLabel = stringResource(R.string.cd_toggle_option, label),
                    ) {
                        onSelect(palette.id)
                    }
                    .testTag("light_theme_${palette.id.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(palette.previewPrimary.copy(alpha = if (enabled) 1f else 0.5f))
                                .border(1.dp, tennisColors.cardBorder, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(palette.previewAccent.copy(alpha = if (enabled) 1f else 0.5f))
                                .border(1.dp, tennisColors.cardBorder, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(palette.previewSurface.copy(alpha = if (enabled) 1f else 0.5f))
                                .border(1.dp, tennisColors.cardBorder, CircleShape),
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            tennisColors.textMuted
                        },
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else tennisColors.textMuted,
                            modifier = Modifier.size(16.dp),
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .expressivePress(interactionSource, pressedScale = 0.98f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_open_link, label),
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = tennisColors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun BackupActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(interactionSource, pressedScale = 0.98f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_run_backup_action, title),
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tennisColors.textMuted,
        )
    }
}
