package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/** How close a conversation is to exhausting its context window. */
public enum class ContextLevel { Normal, Warning, Critical }

/** Token usage for a context window meter. */
@Immutable
public data class ContextUsage(
    val usedTokens: Int,
    val capacityTokens: Int,
) {
    init {
        require(usedTokens >= 0) { "usedTokens must not be negative" }
        require(capacityTokens > 0) { "capacityTokens must be positive" }
    }

    /** Share of the window in use, clamped to 0..1. */
    val ratio: Float get() = (usedTokens.toFloat() / capacityTokens.toFloat()).coerceIn(0f, 1f)

    /** Integer percentage used for labels, clamped to 0..100. */
    val percent: Int get() = (ratio * 100f).roundToInt().coerceIn(0, 100)

    /** Tokens left before the window is full. */
    val remainingTokens: Int get() = (capacityTokens - usedTokens).coerceAtLeast(0)

    /** Warning threshold at 75 percent, critical at 90 percent. */
    val level: ContextLevel
        get() =
            when {
                ratio >= CRITICAL_THRESHOLD -> ContextLevel.Critical
                ratio >= WARNING_THRESHOLD -> ContextLevel.Warning
                else -> ContextLevel.Normal
            }

    public companion object {
        public const val WARNING_THRESHOLD: Float = 0.75f
        public const val CRITICAL_THRESHOLD: Float = 0.90f
    }
}
