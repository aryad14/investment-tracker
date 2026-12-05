package dev.arya.investmenttracker.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Immutable
class AppHaptics(
    private val enabled: Boolean,
    private val feedback: HapticFeedback?
) {
    fun tick() {
        if (enabled) feedback?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun confirm() {
        if (enabled) feedback?.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun rejectOrDestructive() {
        if (enabled) feedback?.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

val LocalAppHaptics = staticCompositionLocalOf {
    AppHaptics(enabled = true, feedback = null)
}

@Composable
fun rememberAppHaptics(enabled: Boolean): AppHaptics {
    val platformHaptics = LocalHapticFeedback.current
    return remember(enabled, platformHaptics) {
        AppHaptics(enabled = enabled, feedback = platformHaptics)
    }
}
