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
    val summerSun: Color,
    val vibrantOrange: Color,
    val fruitDove: Color,
    val racingRed: Color,
    val jasmineGreen: Color,
    val bajaBlue: Color,
    val sparklingGrape: Color,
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
        tennisGreen = AquaSplash,
        onTennisGreen = DeepPoolInk,
        tennisGreenSoft = AquaSplashSoft,
        summerSun = SummerSun,
        vibrantOrange = VibrantOrange,
        fruitDove = FruitDove,
        racingRed = RacingRed,
        jasmineGreen = JasmineGreen,
        bajaBlue = BajaBlue,
        sparklingGrape = SparklingGrape,
        chartBar = BajaBlue,
        success = SuccessJasmine,
        successSoft = SuccessJasmineSoft,
        warning = WarningRacing,
        warningSoft = WarningRacingSoft,
        amber = TieOrangeAmber,
        amberSoft = TieOrangeAmberSoft,
        cardBorder = LightBorder,
        textMuted = TextMutedLight,
        surfaceHard = SurfaceHardColor,
        surfaceClay = SurfaceClayColor,
        surfaceGrass = SurfaceGrassColor,
        surfaceOther = SurfaceOtherColor,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = BajaBlueDeep,
    onPrimary = LightCard,
    primaryContainer = AquaSplashSoft,
    onPrimaryContainer = DeepPoolInk,
    secondary = SparklingGrape,
    onSecondary = LightCard,
    secondaryContainer = Color(0xFFF3E2F2),
    onSecondaryContainer = Color(0xFF331132),
    tertiary = FruitDoveDeep,
    onTertiary = LightCard,
    tertiaryContainer = Color(0xFFFCE2E8),
    onTertiaryContainer = Color(0xFF3D101C),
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

private val DarkColorScheme = darkColorScheme(
    primary = AquaSplash,
    onPrimary = DeepPoolInk,
    primaryContainer = AquaSplashSoftDark,
    onPrimaryContainer = AquaSplash,
    secondary = FruitDove,
    onSecondary = DeepPoolInk,
    secondaryContainer = Color(0xFF3E1C28),
    onSecondaryContainer = Color(0xFFFCDDE4),
    tertiary = JasmineGreen,
    onTertiary = DeepPoolInk,
    tertiaryContainer = Color(0xFF1F3315),
    onTertiaryContainer = Color(0xFFDCF4C8),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkCard,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextMutedDark,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = WarningRacingDark,
    onError = DeepPoolInk,
    errorContainer = WarningRacingSoftDark,
    onErrorContainer = WarningRacingDark,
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
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        TennisExtendedColors(
            tennisGreen = AquaSplash,
            onTennisGreen = DeepPoolInk,
            tennisGreenSoft = AquaSplashSoftDark,
            summerSun = SummerSun,
            vibrantOrange = VibrantOrange,
            fruitDove = FruitDove,
            racingRed = RacingRed,
            jasmineGreen = JasmineGreen,
            bajaBlue = BajaBlue,
            sparklingGrape = SparklingGrape,
            chartBar = AquaSplash,
            success = SuccessJasmineDark,
            successSoft = SuccessJasmineSoftDark,
            warning = WarningRacingDark,
            warningSoft = WarningRacingSoftDark,
            amber = TieOrangeAmberDark,
            amberSoft = TieOrangeAmberSoftDark,
            cardBorder = DarkBorder,
            textMuted = TextMutedDark,
            surfaceHard = BajaBlue,
            surfaceClay = VibrantOrange,
            surfaceGrass = JasmineGreen,
            surfaceOther = FruitDove,
        )
    } else {
        TennisExtendedColors(
            tennisGreen = AquaSplash,
            onTennisGreen = DeepPoolInk,
            tennisGreenSoft = AquaSplashSoft,
            summerSun = SummerSun,
            vibrantOrange = VibrantOrange,
            fruitDove = FruitDove,
            racingRed = RacingRed,
            jasmineGreen = JasmineGreen,
            bajaBlue = BajaBlue,
            sparklingGrape = SparklingGrape,
            chartBar = BajaBlueDeep,
            success = SuccessJasmine,
            successSoft = SuccessJasmineSoft,
            warning = WarningRacing,
            warningSoft = WarningRacingSoft,
            amber = TieOrangeAmber,
            amberSoft = TieOrangeAmberSoft,
            cardBorder = LightBorder,
            textMuted = TextMutedLight,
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
