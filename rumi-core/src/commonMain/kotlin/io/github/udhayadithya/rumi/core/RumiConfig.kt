package io.github.udhayadithya.rumi.core

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Runtime options shared by Rumi primitives and Material 3 components.
 *
 * Components read this from [LocalRumiConfig], so an app can disable motion or haptics once near the root of its
 * composition. Individual component parameters still take precedence where they are exposed.
 */
@Immutable
public data class RumiConfig(
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

/** Ambient configuration used by Rumi components. Defaults to animations and haptics enabled. */
public val LocalRumiConfig: androidx.compose.runtime.ProvidableCompositionLocal<RumiConfig> =
    staticCompositionLocalOf { RumiConfig() }
