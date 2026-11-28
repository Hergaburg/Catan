package com.example.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Tactile haptic intensities mapped to ancient stone, bronze, and obsidian interactions.
 * Uses Android's zero-permission View.performHapticFeedback so no VIBRATE permission is needed
 * and the user's system haptic settings are always respected.
 */
enum class TactilePulse {
    STONE_TAP,
    BRONZE_CONFIRM,
    HEAVY_IMPACT,
    REJECT
}

data class HapticPulseEvent(
    val id: Long,
    val pulse: TactilePulse
)

class AncientHapticsController(private val view: View) {
    fun perform(pulse: TactilePulse) {
        val flag = when (pulse) {
            TactilePulse.STONE_TAP -> HapticFeedbackConstants.CLOCK_TICK
            TactilePulse.BRONZE_CONFIRM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
            }
            TactilePulse.HEAVY_IMPACT -> HapticFeedbackConstants.LONG_PRESS
            TactilePulse.REJECT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
        }
        view.performHapticFeedback(flag)
    }
}

@Composable
fun rememberAncientHaptics(): AncientHapticsController {
    val view = LocalView.current
    return remember(view) { AncientHapticsController(view) }
}
