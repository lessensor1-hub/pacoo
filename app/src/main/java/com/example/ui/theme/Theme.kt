package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PacooExtendedColors(
    val electricIndigo: Color = ElectricIndigo,
    val vividViolet: Color = VividViolet,
    val indigoSoft: Color = IndigoSoft,
    val indigoBorder: Color = IndigoBorder,
    val violetSoft: Color = VioletSoft,
    val flashCoral: Color = FlashCoral,
    val flashOrange: Color = FlashOrange,
    val coralSoft: Color = CoralSoft,
    val coralBorder: Color = CoralBorder,
    val emerald: Color = EmeraldGreen,
    val emeraldDark: Color = EmeraldDark,
    val emeraldSoft: Color = EmeraldSoft,
    val emeraldBorder: Color = EmeraldBorder,
    val gold: Color = WarmGold,
    val goldDeep: Color = WarmGoldDeep,
    val goldSoft: Color = GoldSoft,
    val goldBorder: Color = GoldBorder,
    val platinumCyan: Color = PlatinumCyan,
    val platinumBlue: Color = PlatinumBlue,
    val platinumSoft: Color = PlatinumSoft,
    val platinumBorder: Color = PlatinumBorder,
    val roseError: Color = RoseError,
    val roseSoft: Color = RoseSoft,
    val roseBorder: Color = RoseBorder,
    val slateInk: Color = SlateInk,
    val slateBody: Color = SlateBody,
    val slateMuted: Color = SlateMuted,
    val slateBorder: Color = SlateBorder,
    val slateSurfaceAlt: Color = SlateSurfaceAlt,
    val primaryGradient: Brush = Brush.linearGradient(listOf(ElectricIndigo, VividViolet)),
    val coralGradient: Brush = Brush.linearGradient(listOf(FlashCoral, FlashOrange)),
    val goldGradient: Brush = Brush.linearGradient(listOf(WarmGold, WarmGoldDeep)),
    val platinumGradient: Brush = Brush.linearGradient(listOf(PlatinumCyan, PlatinumBlue))
)

val LocalPacooColors = staticCompositionLocalOf { PacooExtendedColors() }

private val PacooLightColorScheme = lightColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = ElectricIndigoDark,
    secondary = VividViolet,
    onSecondary = Color.White,
    secondaryContainer = VioletSoft,
    onSecondaryContainer = VividViolet,
    tertiary = FlashCoral,
    onTertiary = Color.White,
    tertiaryContainer = CoralSoft,
    onTertiaryContainer = FlashCoral,
    background = SlateBg,
    onBackground = SlateInk,
    surface = SurfaceWhite,
    onSurface = SlateInk,
    surfaceVariant = SlateSurfaceAlt,
    onSurfaceVariant = SlateBody,
    outline = SlateBorder,
    outlineVariant = SlateBorder,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseSoft,
    onErrorContainer = RoseError
)

private val PacooShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PacooTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = PacooExtendedColors()
    CompositionLocalProvider(LocalPacooColors provides extendedColors) {
        MaterialTheme(
            colorScheme = PacooLightColorScheme,
            typography = PacooTypography,
            shapes = PacooShapes,
            content = content
        )
    }
}

object PacooTokens {
    val colors: PacooExtendedColors
        @Composable get() = LocalPacooColors.current
}
