package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.udhayadithya.rumi.core.LocalRumiConfig
import io.github.udhayadithya.rumi.core.LocalRumiContentColor
import io.github.udhayadithya.rumi.core.RumiConfig

/**
 * Provides Rumi runtime options and a Material 3 theme in one place.
 *
 * Color, shape, and typography values default to the enclosing [MaterialTheme], so nesting this inside an existing
 * theme preserves it. Pass explicit values only when the theme needs to be replaced or extended.
 */
@Composable
public fun RumiTheme(
    config: RumiConfig = LocalRumiConfig.current,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    shapes: Shapes = MaterialTheme.shapes,
    typography: Typography = MaterialTheme.typography,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalRumiConfig provides config,
        LocalRumiContentColor provides LocalContentColor.current,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}
