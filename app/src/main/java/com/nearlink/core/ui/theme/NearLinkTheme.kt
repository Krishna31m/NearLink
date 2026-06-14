package com.nearlink.core.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nearlink.core.ui.theme.NearLinkTypography

private val NearLinkDarkColorScheme = darkColorScheme(
    primary = NearLinkPurpleLight,
    onPrimary = Color.White,
    primaryContainer = NearLinkPurpleDark,
    onPrimaryContainer = Color.White,
    secondary = NearLinkCyan,
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF003544),
    onSecondaryContainer = NearLinkCyanLight,
    tertiary = NearLinkPink,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4A0025),
    onTertiaryContainer = NearLinkPinkLight,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceTint = NearLinkPurpleLight,
    outline = DarkDivider,
    outlineVariant = Color(0xFF3A3A52),
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFF4A0015),
    onErrorContainer = Color(0xFFFFB3C1),
    inverseSurface = LightSurface,
    inverseOnSurface = TextPrimaryLight,
    inversePrimary = NearLinkPurple,
    scrim = DarkScrim,
)

private val NearLinkLightColorScheme = lightColorScheme(
    primary = NearLinkPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDD9FF),
    onPrimaryContainer = NearLinkPurpleDark,
    secondary = Color(0xFF006685),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBBEAFF),
    onSecondaryContainer = Color(0xFF001F2A),
    tertiary = Color(0xFFB02060),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E4),
    onTertiaryContainer = Color(0xFF3C001D),
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightDivider,
    outlineVariant = Color(0xFFD0D0E0),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = DarkSurface,
    inverseOnSurface = TextPrimary,
    inversePrimary = NearLinkPurpleLight,
)

data class NearLinkExtendedColors(
    val gradientPrimary: List<Color>,
    val gradientSecondary: List<Color>,
    val gradientAccent: List<Color>,
    val glassBackground: Color,
    val glassBorder: Color,
    val cardBackground: Color,
    val cardElevated: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val online: Color,
    val offline: Color,
    val away: Color,
    val bubbleSent: Color,
    val bubbleSentGradientEnd: Color,
    val bubbleReceived: Color,
    val success: Color,
    val warning: Color,
    val divider: Color,
    val bottomNavBackground: Color,
    val topBarBackground: Color,
    val isDark: Boolean,
)

private val DarkExtendedColors = NearLinkExtendedColors(
    gradientPrimary = listOf(NearLinkPurple, NearLinkPurpleLight, NearLinkViolet),
    gradientSecondary = listOf(NearLinkCyan, NearLinkCyanLight),
    gradientAccent = listOf(NearLinkPink, NearLinkViolet),
    glassBackground = GlassDark,
    glassBorder = GlassDarkBorder,
    cardBackground = DarkCard,
    cardElevated = DarkCardElevated,
    shimmerBase = ShimmerBase,
    shimmerHighlight = ShimmerHighlight,
    online = OnlineGreen,
    offline = OfflineGray,
    away = AwayOrange,
    bubbleSent = BubbleSent,
    bubbleSentGradientEnd = BubbleSentLight,
    bubbleReceived = BubbleReceived,
    success = SuccessGreen,
    warning = WarningAmber,
    divider = DarkDivider,
    bottomNavBackground = Color(0xF00A0A0F),
    topBarBackground = Color(0xCC0A0A0F),
    isDark = true,
)

private val LightExtendedColors = NearLinkExtendedColors(
    gradientPrimary = listOf(NearLinkPurple, NearLinkPurpleLight, NearLinkViolet),
    gradientSecondary = listOf(Color(0xFF006685), NearLinkCyan),
    gradientAccent = listOf(NearLinkPink, NearLinkPurple),
    glassBackground = GlassLight,
    glassBorder = GlassLightBorder,
    cardBackground = LightCard,
    cardElevated = LightSurface,
    shimmerBase = ShimmerBaseLight,
    shimmerHighlight = ShimmerHighlightLight,
    online = SuccessGreenDark,
    offline = OfflineGray,
    away = WarningAmber,
    bubbleSent = NearLinkPurple,
    bubbleSentGradientEnd = NearLinkPurpleLight,
    bubbleReceived = BubbleReceivedLight,
    success = SuccessGreenDark,
    warning = WarningAmber,
    divider = LightDivider,
    bottomNavBackground = Color(0xF0FFFFFF),
    topBarBackground = Color(0xCCF8F8FF),
    isDark = false,
)

val LocalNearLinkColors = staticCompositionLocalOf { DarkExtendedColors }

@Composable
fun NearLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NearLinkDarkColorScheme
        else -> NearLinkLightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalNearLinkColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NearLinkTypography,
            content = content,
        )
    }
}

val MaterialTheme.nearLink: NearLinkExtendedColors
    @Composable get() = LocalNearLinkColors.current
