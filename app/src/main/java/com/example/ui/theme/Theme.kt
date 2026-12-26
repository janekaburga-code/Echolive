package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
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
data class EchoExtraColors(
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassBorderCyan: Color,
    val liveRed: Color,
    val vipGold: Color,
    val vipAmber: Color,
    val onlineGreen: Color,
    val subtleText: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val isDark: Boolean,
)

val LocalEchoColors = staticCompositionLocalOf {
    EchoExtraColors(
        glassSurface = GlassCard,
        glassElevated = GlassCardElevated,
        glassBorder = GlassBorder,
        glassBorderCyan = GlassBorderCyan,
        liveRed = LiveCrimson,
        vipGold = VipGold,
        vipAmber = VipAmber,
        onlineGreen = EmeraldOnline,
        subtleText = InkSubtle,
        backgroundTop = DeepNavy,
        backgroundBottom = VoidObsidian,
        isDark = true,
    )
}

val LocalMotionIntensity = staticCompositionLocalOf { "HIGH" }

private val DarkColors = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281A55),
    onPrimaryContainer = Color(0xFFE7DAFF),
    secondary = NeonCyan,
    onSecondary = VoidObsidian,
    secondaryContainer = Color(0xFF0A3242),
    onSecondaryContainer = Color(0xFFC2F8FF),
    tertiary = NeonMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF47122D),
    onTertiaryContainer = Color(0xFFFFD6E8),
    background = VoidObsidian,
    onBackground = InkWhite,
    surface = DeepNavy,
    onSurface = InkWhite,
    surfaceVariant = MidnightSurface,
    onSurfaceVariant = InkMuted,
    outline = GlassBorder,
    error = LiveCrimson,
    onError = Color.White,
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E0FF),
    onPrimaryContainer = Color(0xFF220066),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F4FC),
    onSecondaryContainer = Color(0xFF00303B),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9EA),
    onTertiaryContainer = Color(0xFF4D0024),
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightBorder,
    error = Color(0xFFD9264E),
    onError = Color.White,
)

private val EchoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun EchoLiveTheme(
    themeMode: String = "DARK",
    motionLevel: String = "HIGH",
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        "LIGHT" -> false
        "AUTO" -> isSystemInDarkTheme()
        else -> true
    }

    val extra = if (useDark) {
        EchoExtraColors(
            glassSurface = GlassCard,
            glassElevated = GlassCardElevated,
            glassBorder = GlassBorder,
            glassBorderCyan = GlassBorderCyan,
            liveRed = LiveCrimson,
            vipGold = VipGold,
            vipAmber = VipAmber,
            onlineGreen = EmeraldOnline,
            subtleText = InkSubtle,
            backgroundTop = DeepNavy,
            backgroundBottom = VoidObsidian,
            isDark = true,
        )
    } else {
        EchoExtraColors(
            glassSurface = Color(0xEBFFFFFF),
            glassElevated = Color(0xFFFFFFFF),
            glassBorder = LightBorder,
            glassBorderCyan = Color(0x330099B8),
            liveRed = Color(0xFFE01F4F),
            vipGold = Color(0xFFD4920A),
            vipAmber = Color(0xFFC47100),
            onlineGreen = Color(0xFF00A854),
            subtleText = Color(0xFF7B85A8),
            backgroundTop = Color(0xFFECEFFA),
            backgroundBottom = LightCanvas,
            isDark = false,
        )
    }

    val colorScheme = if (useDark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalEchoColors provides extra,
        LocalMotionIntensity provides motionLevel,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EchoTypography,
            shapes = EchoShapes,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content,
            )
        }
    }
}
