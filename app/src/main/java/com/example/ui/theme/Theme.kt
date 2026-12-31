package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.auth.findActivity
import com.example.data.model.LightColorTheme

@Immutable
data class TennisExtendedColors(
    val tennisGreen: Color,
    val onTennisGreen: Color,
    val tennisGreenSoft: Color,
    val racingRed: Color,
    val jasmineGreen: Color,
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

@Immutable
data class LightThemePalette(
    val id: LightColorTheme,
    val labelResId: Int,
    val colorScheme: ColorScheme,
    val extendedColors: TennisExtendedColors,
    val previewPrimary: Color,
    val previewAccent: Color,
    val previewSurface: Color,
    val swatches: List<Color> = emptyList(),
)

private val AquaSplashLightColorScheme = lightColorScheme(
    primary = AquaSplashDeep,
    onPrimary = LightCard,
    primaryContainer = AquaSplashSoft,
    onPrimaryContainer = DeepPoolInk,
    secondary = BajaBlue,
    onSecondary = LightCard,
    secondaryContainer = BajaBlueSoft,
    onSecondaryContainer = DeepPoolInk,
    tertiary = FruitDoveDeep,
    onTertiary = LightCard,
    tertiaryContainer = FruitDoveSoft,
    onTertiaryContainer = FruitDoveInk,
    background = LightBackground,
    onBackground = DeepPoolInk,
    surface = LightCard,
    onSurface = DeepPoolInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextMutedLight,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = WarningRacing,
    onError = LightCard,
    errorContainer = WarningRacingSoft,
    onErrorContainer = WarningRacing,
)

private val AquaSplashExtendedColors = TennisExtendedColors(
    tennisGreen = AquaSplash,
    onTennisGreen = DeepPoolInk,
    tennisGreenSoft = AquaSplashSoft,
    racingRed = RacingRed,
    jasmineGreen = JasmineGreen,
    chartBar = AquaSplashDeep,
    success = SuccessJasmine,
    successSoft = SuccessJasmineSoft,
    warning = WarningRacing,
    warningSoft = WarningRacingSoft,
    amber = SummerSunInk,
    amberSoft = SummerSunSoft,
    cardBorder = LightBorder,
    textMuted = TextMutedLight,
    surfaceHard = SurfaceHardColor,
    surfaceClay = SurfaceClayColor,
    surfaceGrass = SurfaceGrassColor,
    surfaceOther = SurfaceOtherColor,
)

val LightThemePalettes: List<LightThemePalette> = listOf(
    LightThemePalette(
        id = LightColorTheme.AQUA_SPLASH,
        labelResId = R.string.light_theme_aqua_splash,
        colorScheme = AquaSplashLightColorScheme,
        extendedColors = AquaSplashExtendedColors,
        previewPrimary = AquaSplash,
        previewAccent = SummerSun,
        previewSurface = LightBackground,
        swatches = listOf(
            RacingRed,
            VibrantOrange,
            SparklingGrape,
            FruitDove,
            JasmineGreen,
            BajaBlue,
            SummerSun,
            AquaSplash,
        ),
    ),
    // Add future light color themes here (and in LightColorTheme enum).
)

fun resolveLightThemePalette(theme: LightColorTheme): LightThemePalette =
    LightThemePalettes.firstOrNull { it.id == theme } ?: LightThemePalettes.first()

val LocalTennisColors = staticCompositionLocalOf { AquaSplashExtendedColors }

private val DefaultMaterialDarkColorScheme = darkColorScheme(
    primary = M3DarkPrimary,
    onPrimary = M3DarkOnPrimary,
    primaryContainer = M3DarkPrimaryContainer,
    onPrimaryContainer = M3DarkOnPrimaryContainer,
    secondary = M3DarkSecondary,
    onSecondary = M3DarkOnSecondary,
    secondaryContainer = M3DarkSecondaryContainer,
    onSecondaryContainer = M3DarkOnSecondaryContainer,
    tertiary = M3DarkTertiary,
    onTertiary = M3DarkOnTertiary,
    tertiaryContainer = M3DarkTertiaryContainer,
    onTertiaryContainer = M3DarkOnTertiaryContainer,
    background = M3DarkBackground,
    onBackground = M3DarkOnSurface,
    surface = M3DarkSurface,
    onSurface = M3DarkOnSurface,
    surfaceVariant = M3DarkSurfaceContainerHigh,
    onSurfaceVariant = M3DarkOnSurfaceVariant,
    surfaceContainerLowest = M3DarkSurfaceContainerLowest,
    surfaceContainerLow = M3DarkSurfaceContainerLow,
    surfaceContainer = M3DarkSurfaceContainer,
    surfaceContainerHigh = M3DarkSurfaceContainerHigh,
    surfaceContainerHighest = M3DarkSurfaceContainerHighest,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    error = M3DarkError,
    onError = M3DarkOnError,
    errorContainer = M3DarkErrorContainer,
    onErrorContainer = M3DarkOnErrorContainer,
)

private val DefaultMaterialDarkExtendedColors = TennisExtendedColors(
    tennisGreen = M3DarkPrimary,
    onTennisGreen = M3DarkOnPrimary,
    tennisGreenSoft = M3DarkAccentSoft,
    racingRed = M3DarkWarning,
    jasmineGreen = M3DarkSuccess,
    chartBar = M3DarkPrimary,
    success = M3DarkSuccess,
    successSoft = M3DarkSuccessSoft,
    warning = M3DarkWarning,
    warningSoft = M3DarkWarningSoft,
    amber = M3DarkAmber,
    amberSoft = M3DarkAmberSoft,
    cardBorder = M3DarkSurfaceContainerHighest,
    textMuted = M3DarkOnSurfaceVariant,
    surfaceHard = M3DarkSurfaceHard,
    surfaceClay = M3DarkAmber,
    surfaceGrass = M3DarkSuccess,
    surfaceOther = M3DarkSurfaceOther,
)

// Material 3 Expressive Shape Scale
val TennisShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun TennisScoreSPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lightColorTheme: LightColorTheme = LightColorTheme.AQUA_SPLASH,
    content: @Composable () -> Unit,
) {
    val lightPalette = resolveLightThemePalette(lightColorTheme)
    val colorScheme = if (darkTheme) DefaultMaterialDarkColorScheme else lightPalette.colorScheme
    val extendedColors = if (darkTheme) DefaultMaterialDarkExtendedColors else lightPalette.extendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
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
