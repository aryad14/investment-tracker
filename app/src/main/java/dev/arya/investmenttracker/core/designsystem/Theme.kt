package dev.arya.investmenttracker.core.designsystem

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

enum class ThemePreference(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

private val FallbackLightColorScheme = lightColorScheme(
    primary = WealthLightPrimary,
    onPrimary = WealthLightOnPrimary,
    primaryContainer = WealthLightPrimaryContainer,
    onPrimaryContainer = WealthLightOnPrimaryContainer,
    secondary = WealthLightSecondary,
    onSecondary = WealthLightOnSecondary,
    secondaryContainer = WealthLightSecondaryContainer,
    onSecondaryContainer = WealthLightOnSecondaryContainer,
    tertiary = WealthLightTertiary,
    onTertiary = WealthLightOnTertiary,
    tertiaryContainer = WealthLightTertiaryContainer,
    onTertiaryContainer = WealthLightOnTertiaryContainer,
    background = WealthLightBackground,
    surface = WealthLightSurface,
    surfaceContainerLow = WealthLightSurfaceContainerLow,
    surfaceContainer = WealthLightSurfaceContainer,
    surfaceContainerHigh = WealthLightSurfaceContainerHigh
)

private val FallbackDarkColorScheme = darkColorScheme(
    primary = WealthDarkPrimary,
    onPrimary = WealthDarkOnPrimary,
    primaryContainer = WealthDarkPrimaryContainer,
    onPrimaryContainer = WealthDarkOnPrimaryContainer,
    secondary = WealthDarkSecondary,
    onSecondary = WealthDarkOnSecondary,
    secondaryContainer = WealthDarkSecondaryContainer,
    onSecondaryContainer = WealthDarkOnSecondaryContainer,
    tertiary = WealthDarkTertiary,
    onTertiary = WealthDarkOnTertiary,
    tertiaryContainer = WealthDarkTertiaryContainer,
    onTertiaryContainer = WealthDarkOnTertiaryContainer,
    background = WealthDarkBackground,
    surface = WealthDarkSurface,
    surfaceContainerLow = WealthDarkSurfaceContainerLow,
    surfaceContainer = WealthDarkSurfaceContainer,
    surfaceContainerHigh = WealthDarkSurfaceContainerHigh
)

@Immutable
data class SemanticFinanceColors(
    val gain: Color,
    val gainContainer: Color,
    val onGainContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val onLossContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val chartPalette: List<Color>
)

val LocalSemanticFinanceColors = staticCompositionLocalOf {
    SemanticFinanceColors(
        gain = Color(0xFF146C2E),
        gainContainer = Color(0xFFC8F5D4),
        onGainContainer = Color(0xFF072711),
        loss = Color(0xFFBA1A1A),
        lossContainer = Color(0xFFFFDAD6),
        onLossContainer = Color(0xFF410002),
        neutral = Color(0xFF5D6670),
        neutralContainer = Color(0xFFE7ECF2),
        chartPalette = listOf(
            Color(0xFF0E6BA8),
            Color(0xFF0F6D59),
            Color(0xFF7B4F9D),
            Color(0xFFD97706),
            Color(0xFF146C2E),
            Color(0xFFBE185D),
            Color(0xFF0284C7),
            Color(0xFF4E6073)
        )
    )
}

private fun buildSemanticColors(
    colorScheme: ColorScheme,
    darkTheme: Boolean
): SemanticFinanceColors {
    val gain = if (darkTheme) Color(0xFF6DD58C) else Color(0xFF136F32)
    val gainContainer = if (darkTheme) Color(0xFF0E3E21) else Color(0xFFC7F3D3)
    val onGainContainer = if (darkTheme) Color(0xFFBDF7CB) else Color(0xFF052410)

    val loss = if (darkTheme) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)
    val lossContainer = if (darkTheme) Color(0xFF5B1414) else Color(0xFFFFDAD6)
    val onLossContainer = if (darkTheme) Color(0xFFFFDAD6) else Color(0xFF410002)

    val palette = listOf(
        colorScheme.primary,
        colorScheme.tertiary,
        gain,
        lerp(colorScheme.primary, colorScheme.tertiary, 0.5f),
        colorScheme.secondary,
        Color(0xFFD97706),
        Color(0xFF8B5CF6),
        Color(0xFF0891B2),
        colorScheme.error,
        colorScheme.outline
    )

    return SemanticFinanceColors(
        gain = gain,
        gainContainer = gainContainer,
        onGainContainer = onGainContainer,
        loss = loss,
        lossContainer = lossContainer,
        onLossContainer = onLossContainer,
        neutral = colorScheme.onSurfaceVariant,
        neutralContainer = colorScheme.surfaceContainerHighest,
        chartPalette = palette
    )
}

@Composable
fun PersonalWealthTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    dynamicColor: Boolean = true,
    reducedMotionPreference: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val context = LocalContext.current
    val systemAnimScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    val effectiveReducedMotion = reducedMotionPreference || systemAnimScale == 0f

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val semanticColors = buildSemanticColors(colorScheme, darkTheme)
    val appHaptics = rememberAppHaptics(hapticsEnabled)

    CompositionLocalProvider(
        LocalSemanticFinanceColors provides semanticColors,
        LocalReducedMotion provides effectiveReducedMotion,
        LocalAppHaptics provides appHaptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PersonalWealthTypography,
            shapes = PersonalWealthShapes,
            content = content
        )
    }
}
