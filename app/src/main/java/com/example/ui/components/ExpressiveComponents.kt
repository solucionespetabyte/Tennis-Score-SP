package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalTennisColors

fun <T> expressiveSpatialSpring() = spring<T>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)

fun <T> expressiveEffectSpring() = spring<T>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium,
)

fun Modifier.expressivePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = expressiveSpatialSpring(),
        label = "expressive_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun rememberExpressiveShape(
    pressed: Boolean,
    selected: Boolean = false,
    restingRadius: Dp = 24.dp,
    selectedRadius: Dp = 14.dp,
    pressedRadius: Dp = 12.dp,
): Shape {
    val target = when {
        pressed -> pressedRadius
        selected -> selectedRadius
        else -> restingRadius
    }
    val radius by animateDpAsState(
        targetValue = target,
        animationSpec = expressiveSpatialSpring(),
        label = "expressive_corner_radius",
    )
    return RoundedCornerShape(radius)
}

@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingRadius: Dp = 24.dp,
    pressedRadius: Dp = 14.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = LocalTennisColors.current.tennisGreen,
        contentColor = LocalTennisColors.current.onTennisGreen,
    ),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberExpressiveShape(
        pressed = pressed && enabled,
        restingRadius = restingRadius,
        pressedRadius = pressedRadius,
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier.expressivePress(interactionSource, pressedScale = if (enabled) 0.96f else 1f),
        content = content,
    )
}

@Composable
fun ExpressiveOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restingRadius: Dp = 24.dp,
    pressedRadius: Dp = 14.dp,
    border: BorderStroke? = BorderStroke(1.dp, LocalTennisColors.current.cardBorder),
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberExpressiveShape(
        pressed = pressed && enabled,
        restingRadius = restingRadius,
        pressedRadius = pressedRadius,
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        border = border,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier.expressivePress(interactionSource, pressedScale = if (enabled) 0.96f else 1f),
        content = content,
    )
}

@Composable
fun ExpressiveTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
    ),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        modifier = modifier.expressivePress(interactionSource, pressedScale = if (enabled) 0.95f else 1f),
        content = content,
    )
}

@Composable
fun ExpressiveChipButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = LocalTennisColors.current.tennisGreen,
    selectedContentColor: Color = LocalTennisColors.current.onTennisGreen,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val tennisColors = LocalTennisColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = rememberExpressiveShape(
        pressed = pressed,
        selected = selected,
        restingRadius = 20.dp,
        selectedRadius = 12.dp,
        pressedRadius = 10.dp,
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surface,
        animationSpec = expressiveEffectSpring(),
        label = "chip_bg",
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = expressiveEffectSpring(),
        label = "chip_fg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else tennisColors.cardBorder,
        animationSpec = expressiveEffectSpring(),
        label = "chip_border",
    )

    Surface(
        color = bgColor,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .minimumInteractiveComponentSize()
            .expressivePress(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClickLabel = stringResource(R.string.cd_toggle_option, label),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ExpressiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tennisColors = LocalTennisColors.current
    val confirmColor = if (isDestructive) tennisColors.warning else MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = { Text(text = message) },
        confirmButton = {
            ExpressiveTextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = confirmColor),
            ) {
                Text(text = confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            ExpressiveTextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = tennisColors.textMuted),
            ) {
                Text(text = dismissLabel)
            }
        },
    )
}

