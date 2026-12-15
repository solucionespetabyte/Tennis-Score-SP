package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.countryCodeToFlagEmoji
import com.example.data.model.countryDisplayName
import com.example.data.model.getLocalizedCountries
import com.example.data.model.normalizeCountryCode
import com.example.ui.theme.LocalTennisColors
import java.text.Normalizer

@Composable
fun NationalityFlagBadge(
    countryCode: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    decorative: Boolean = false,
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    val flagEmoji = remember(countryCode) { countryCodeToFlagEmoji(countryCode) }
    val countryName = remember(countryCode, appLocale) { countryDisplayName(countryCode, appLocale) }
    val genericCd = stringResource(R.string.cd_generic_flag)

    val badgeWidth = if (compact) 21.dp else 25.dp
    val badgeHeight = if (compact) 15.dp else 18.dp
    val cornerRadius = if (compact) 4.dp else 5.dp
    val emojiSize = if (compact) 11.sp else 13.sp
    val iconSize = if (compact) 10.dp else 12.dp

    val semanticsModifier = if (decorative) {
        Modifier
    } else {
        Modifier.semantics {
            contentDescription = countryName ?: genericCd
        }
    }

    if (flagEmoji != null) {
        Box(
            modifier = modifier
                .then(semanticsModifier)
                .size(width = badgeWidth, height = badgeHeight)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .border(0.75.dp, tennisColors.cardBorder, RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = flagEmoji,
                fontSize = emojiSize,
                lineHeight = emojiSize,
            )
        }
    } else {
        Box(
            modifier = modifier
                .then(semanticsModifier)
                .size(width = badgeWidth, height = badgeHeight)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color.White)
                .border(1.dp, tennisColors.cardBorder, RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Flag,
                contentDescription = null,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun NationalityDropdownField(
    selectedCode: String?,
    onSelect: (String?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    testTag: String = "nationality_dropdown",
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    var showPicker by rememberSaveable(testTag) { mutableStateOf(false) }

    val normalized = normalizeCountryCode(selectedCode)
    val selectedName = remember(normalized, appLocale) {
        countryDisplayName(normalized, appLocale)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberExpressiveShape(
        pressed = pressed,
        restingRadius = 16.dp,
        pressedRadius = 12.dp,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = shape,
            border = BorderStroke(1.dp, tennisColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .expressivePress(interactionSource, pressedScale = 0.985f)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.DropdownList,
                    onClickLabel = stringResource(R.string.cd_select_nationality),
                ) {
                    showPicker = true
                }
                .testTag(testTag),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NationalityFlagBadge(countryCode = normalized, decorative = true)
                Text(
                    text = selectedName ?: stringResource(R.string.nationality_not_set),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selectedName != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selectedName != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        tennisColors.textMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (normalized != null) {
                    IconButton(
                        onClick = { onSelect(null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("${testTag}_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_nationality),
                            tint = tennisColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
    }

    if (showPicker) {
        NationalityPickerDialog(
            selectedCode = normalized,
            onSelect = { code ->
                onSelect(code)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun NationalityPickerDialog(
    selectedCode: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val appLocale = rememberAppLocale()
    var query by rememberSaveable { mutableStateOf("") }

    val countries = remember(appLocale) { getLocalizedCountries(appLocale) }
    val filtered = remember(countries, query) {
        val normQuery = normalizeDiacritics(query.trim())
        if (normQuery.isEmpty()) {
            countries
        } else {
            countries.filter { option ->
                normalizeDiacritics(option.name).contains(normQuery) ||
                    option.code.lowercase().contains(normQuery)
            }
        }
    }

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
                .fillMaxWidth()
                .heightIn(max = 520.dp),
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
                    Text(
                        text = stringResource(R.string.nationality_picker_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.nationality_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedBorderColor = tennisColors.cardBorder,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nationality_search_input"),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (query.isBlank()) {
                        item(key = "none_option") {
                            val noneSelected = selectedCode == null
                            CountryPickerRow(
                                flagCode = null,
                                label = stringResource(R.string.nationality_none_option),
                                selected = noneSelected,
                                onClick = { onSelect(null) },
                                modifier = Modifier.testTag("nationality_option_none"),
                            )
                            HorizontalDivider(
                                color = tennisColors.cardBorder,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = stringResource(R.string.nationality_empty_search),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tennisColors.textMuted,
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.code }) { option ->
                            val isSelected = selectedCode == option.code
                            CountryPickerRow(
                                flagCode = option.code,
                                label = option.name,
                                selected = isSelected,
                                onClick = { onSelect(option.code) },
                                modifier = Modifier.testTag("nationality_option_${option.code}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryPickerRow(
    flagCode: String?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tennisColors = LocalTennisColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberExpressiveShape(
        pressed = pressed,
        selected = selected,
        restingRadius = 16.dp,
        selectedRadius = 14.dp,
        pressedRadius = 10.dp,
    )

    Surface(
        color = if (selected) tennisColors.tennisGreenSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = shape,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) tennisColors.tennisGreen else tennisColors.cardBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .expressivePress(interactionSource, pressedScale = 0.985f)
            .clip(shape)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClickLabel = stringResource(R.string.cd_toggle_option, label),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NationalityFlagBadge(countryCode = flagCode, decorative = true)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Surface(
                    color = tennisColors.tennisGreen,
                    shape = CircleShape,
                    modifier = Modifier.size(22.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = tennisColors.onTennisGreen,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            } else if (flagCode != null) {
                Text(
                    text = flagCode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tennisColors.textMuted,
                )
            }
        }
    }
}

private fun normalizeDiacritics(raw: String): String {
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return buildString(decomposed.length) {
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                append(ch.lowercaseChar())
            }
        }
    }
}
