package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TennisExtendedColors(
    val tennisGreen: Color,
    val onTennisGreen: Color,
    val tennisGreenSoft: Color,
    val chartBar: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val cardBorder: Color,
    val textMuted: Color,
    val surfaceHard: Color,
    val surfaceClay: Color,
    val surfaceGrass: Color,
    val surfaceOther: Color,
)

val LocalTennisColors = staticCompositionLocalOf {
    TennisExtendedColors(
        tennisGreen = TennisGreen,
        onTennisGreen = ObsidianBlack,
        tennisGreenSoft = TennisGreenSoft,
        chartBar = TennisGreenChartLight,
        success = SuccessGreen,
        successSoft = SuccessGreenSoft,
        warning = WarningRed,
        warningSoft = WarningRedSoft,
        amber = AmberTied,
        amberSoft = AmberTiedSoft,
        cardBorder = LightBorder,
        textMuted = TextGrey,
        surfaceHard = SurfaceHardColor,
        surfaceClay = SurfaceClayColor,
        surfaceGrass = SurfaceGrassColor,
        surfaceOther = SurfaceOtherColor,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = LightCard,
    primaryContainer = TennisGreenSoft,
    onPrimaryContainer = ObsidianBlack,
    secondary = ObsidianBlack,
    onSecondary = LightCard,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = ObsidianBlack,
    tertiary = SuccessGreen,
    onTertiary = LightCard,
    background = LightBackground,
    onBackground = ObsidianBlack,
    surface = LightCard,
    onSurface = ObsidianBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextGrey,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = WarningRed,
    onError = LightCard,
    errorContainer = WarningRedSoft,
    onErrorContainer = WarningRed,
)

private val DarkColorScheme = darkColorScheme(
    primary = TennisGreen,
    onPrimary = ObsidianBlack,
    primaryContainer = TennisGreenSoftDark,
    onPrimaryContainer = TennisGreen,
    secondary = TextPrimaryDark,
    onSecondary = ObsidianBlack,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = SuccessGreenDark,
    onTertiary = ObsidianBlack,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkCard,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextGreyDark,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = WarningRedDark,
    onError = ObsidianBlack,
    errorContainer = WarningRedSoftDark,
    onErrorContainer = WarningRedDark,
)

val TennisShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TennisScoreSPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        TennisExtendedColors(
            tennisGreen = TennisGreen,
            onTennisGreen = ObsidianBlack,
            tennisGreenSoft = TennisGreenSoftDark,
            chartBar = TennisGreen,
            success = SuccessGreenDark,
            successSoft = SuccessGreenSoftDark,
            warning = WarningRedDark,
            warningSoft = WarningRedSoftDark,
            amber = AmberTiedDark,
            amberSoft = AmberTiedSoftDark,
            cardBorder = DarkBorder,
            textMuted = TextGreyDark,
            surfaceHard = SurfaceHardColor,
            surfaceClay = SurfaceClayColor,
            surfaceGrass = SurfaceGrassColor,
            surfaceOther = SurfaceOtherColor,
        )
    } else {
        TennisExtendedColors(
            tennisGreen = TennisGreen,
            onTennisGreen = ObsidianBlack,
            tennisGreenSoft = TennisGreenSoft,
            chartBar = TennisGreenChartLight,
            success = SuccessGreen,
            successSoft = SuccessGreenSoft,
            warning = WarningRed,
            warningSoft = WarningRedSoft,
            amber = AmberTied,
            amberSoft = AmberTiedSoft,
            cardBorder = LightBorder,
            textMuted = TextGrey,
            surfaceHard = SurfaceHardColor,
            surfaceClay = SurfaceClayColor,
            surfaceGrass = SurfaceGrassColor,
            surfaceOther = SurfaceOtherColor,
        )
    }

    CompositionLocalProvider(LocalTennisColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TennisTypography,
            shapes = TennisShapes,
            content = content,
        )
    }
}
