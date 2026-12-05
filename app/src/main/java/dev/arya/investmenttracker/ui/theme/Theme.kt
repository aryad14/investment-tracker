package dev.arya.investmenttracker.ui.theme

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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val FallbackLightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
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
        gainContainer = Color(0xFFC4EED0),
        onGainContainer = Color(0xFF072711),
        loss = Color(0xFFB3261E),
        lossContainer = Color(0xFFF9DEDC),
        onLossContainer = Color(0xFF410E0B),
        neutral = Color(0xFF5E5E5E),
        neutralContainer = Color(0xFFE6E6E6),
        chartPalette = listOf(
            Color(0xFF4F46E5),
            Color(0xFF0D9488),
            Color(0xFFD97706),
            Color(0xFFDB2777)
        )
    )
}

private fun buildSemanticColors(
    colorScheme: ColorScheme,
    darkTheme: Boolean
): SemanticFinanceColors {
    val baseGain = if (darkTheme) Color(0xFF6DD58C) else Color(0xFF146C2E)
    val gain = lerp(baseGain, colorScheme.primary, 0.14f)
    val gainContainer = if (darkTheme) {
        lerp(Color(0xFF0F3D22), colorScheme.primaryContainer, 0.22f)
    } else {
        lerp(Color(0xFFC8F5D4), colorScheme.primaryContainer, 0.20f)
    }
    val onGainContainer = if (darkTheme) Color(0xFFC4F5D2) else Color(0xFF072711)

    val loss = colorScheme.error
    val lossContainer = colorScheme.errorContainer
    val onLossContainer = colorScheme.onErrorContainer

    val palette = listOf(
        colorScheme.primary,
        colorScheme.tertiary,
        colorScheme.secondary,
        lerp(colorScheme.primary, colorScheme.tertiary, 0.5f),
        gain,
        lerp(colorScheme.secondary, colorScheme.error, 0.45f),
        lerp(colorScheme.tertiary, colorScheme.primaryContainer, 0.4f),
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
fun InvestmentTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val semanticColors = buildSemanticColors(colorScheme, darkTheme)

    CompositionLocalProvider(LocalSemanticFinanceColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpressiveTypography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}
