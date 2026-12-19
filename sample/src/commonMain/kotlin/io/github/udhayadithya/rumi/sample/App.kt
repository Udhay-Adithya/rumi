package io.github.udhayadithya.rumi.sample

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.RumiConfig
import io.github.udhayadithya.rumi.material3.RumiTheme

private val ExpandedBreakpoint = 760.dp
private val TopBarMinHeight = 64.dp
private val GlyphSize = 24.dp
private val GlyphStroke = 2.dp

private val RumiLightColors =
    lightColorScheme(
        primary = Color(0xFF4B41C8),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE4DFFF),
        onPrimaryContainer = Color(0xFF13006B),
        secondary = Color(0xFF006B5F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF9FF2E2),
        onSecondaryContainer = Color(0xFF00201C),
        tertiary = Color(0xFF8B5000),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDCBE),
        onTertiaryContainer = Color(0xFF2D1600),
    )

private val RumiDarkColors =
    darkColorScheme(
        primary = Color(0xFFC5C0FF),
        onPrimary = Color(0xFF2310A3),
        primaryContainer = Color(0xFF3A2FB0),
        onPrimaryContainer = Color(0xFFE4DFFF),
        secondary = Color(0xFF83D5C7),
        onSecondary = Color(0xFF003731),
        secondaryContainer = Color(0xFF005048),
        onSecondaryContainer = Color(0xFF9FF2E2),
        tertiary = Color(0xFFFFB86B),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF693C00),
        onTertiaryContainer = Color(0xFFFFDCBE),
    )

private enum class AppDestination(
    val label: String,
) {
    Workbench("Workbench"),
    Gallery("Gallery"),
    Workflow("Workflow"),
    Voice("Voice"),
}

@Composable
public fun App() {
    val systemDark = isSystemInDarkTheme()
    var themeMode by rememberSaveable { mutableIntStateOf(THEME_SYSTEM) }
    val darkTheme =
        when (themeMode) {
            THEME_LIGHT -> false
            THEME_DARK -> true
            else -> systemDark
        }
    var animationsEnabled by rememberSaveable { mutableStateOf(true) }
    var hapticsEnabled by rememberSaveable { mutableStateOf(true) }
    var destinationName by rememberSaveable { mutableStateOf(AppDestination.Workbench.name) }
    val destination = AppDestination.entries.firstOrNull { it.name == destinationName } ?: AppDestination.Workbench
    val config =
        remember(animationsEnabled, hapticsEnabled) {
            RumiConfig(animationsEnabled = animationsEnabled, hapticsEnabled = hapticsEnabled)
        }

    MaterialTheme(colorScheme = if (darkTheme) RumiDarkColors else RumiLightColors) {
        RumiTheme(config = config) {
            RumiSampleRoot(
                destination = destination,
                onDestinationChange = { destinationName = it.name },
                darkTheme = darkTheme,
                onToggleTheme = { themeMode = if (darkTheme) THEME_LIGHT else THEME_DARK },
                animationsEnabled = animationsEnabled,
                onAnimationsChange = { animationsEnabled = it },
                hapticsEnabled = hapticsEnabled,
                onHapticsChange = { hapticsEnabled = it },
            )
        }
    }
}

@Composable
private fun RumiSampleRoot(
    destination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    animationsEnabled: Boolean,
    onAnimationsChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val workbench = remember(scope) { WorkbenchController(scope) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expanded = maxWidth >= ExpandedBreakpoint
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                SampleTopBar(darkTheme = darkTheme, onToggleTheme = onToggleTheme)
            },
            bottomBar = {
                if (!expanded) {
                    SampleBottomBar(destination = destination, onDestinationChange = onDestinationChange)
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (expanded) {
                    SampleRail(destination = destination, onDestinationChange = onDestinationChange)
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (destination) {
                        AppDestination.Workbench -> WorkbenchScreen(controller = workbench)
                        AppDestination.Gallery ->
                            GalleryScreen(
                                animationsEnabled = animationsEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onAnimationsChange = onAnimationsChange,
                                onHapticsChange = onHapticsChange,
                            )
                        AppDestination.Workflow -> WorkflowScreen()
                        AppDestination.Voice -> VoiceScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleTopBar(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = TopBarMinHeight)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                androidx.compose.foundation.layout.Arrangement
                    .spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Rumi", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Agentic UI toolkit",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onToggleTheme,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Toggle color theme"
                    },
            ) {
                Text(if (darkTheme) "Light mode" else "Dark mode")
            }
        }
    }
}

@Composable
private fun SampleBottomBar(
    destination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        AppDestination.entries.forEach { item ->
            NavigationBarItem(
                selected = item == destination,
                onClick = { onDestinationChange(item) },
                icon = { NavGlyph(item) },
                label = { Text(item.label) },
                alwaysShowLabel = true,
            )
        }
    }
}

@Composable
private fun SampleRail(
    destination: AppDestination,
    onDestinationChange: (AppDestination) -> Unit,
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AppDestination.entries.forEach { item ->
            NavigationRailItem(
                selected = item == destination,
                onClick = { onDestinationChange(item) },
                icon = { NavGlyph(item) },
                label = { Text(item.label) },
                alwaysShowLabel = true,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun NavGlyph(destination: AppDestination) {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(GlyphSize).clearAndSetSemantics {}) {
        val width = size.width
        val height = size.height
        val strokeWidth = GlyphStroke.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (destination) {
            AppDestination.Workbench -> drawWorkbenchGlyph(color, width, height, strokeWidth, stroke)
            AppDestination.Gallery -> drawGalleryGlyph(color, width, height, stroke)
            AppDestination.Workflow -> drawWorkflowGlyph(color, width, height, stroke)
            AppDestination.Voice -> drawVoiceGlyph(color, width, height, strokeWidth)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWorkbenchGlyph(
    color: Color,
    width: Float,
    height: Float,
    strokeWidth: Float,
    stroke: Stroke,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(width * 0.08f, height * 0.12f),
        size = Size(width * 0.84f, height * 0.64f),
        cornerRadius = CornerRadius(width * 0.2f, width * 0.2f),
        style = stroke,
    )
    drawLine(
        color,
        Offset(width * 0.32f, height * 0.76f),
        Offset(width * 0.2f, height * 0.92f),
        strokeWidth,
        StrokeCap.Round,
    )
    drawLine(
        color,
        Offset(width * 0.32f, height * 0.76f),
        Offset(width * 0.48f, height * 0.76f),
        strokeWidth,
        StrokeCap.Round,
    )
    listOf(0.34f, 0.5f, 0.66f).forEach { x ->
        drawCircle(color = color, radius = width * 0.045f, center = Offset(width * x, height * 0.44f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGalleryGlyph(
    color: Color,
    width: Float,
    height: Float,
    stroke: Stroke,
) {
    for (column in 0..1) {
        for (row in 0..1) {
            drawRoundRect(
                color = color,
                topLeft = Offset(width * (0.1f + column * 0.48f), height * (0.1f + row * 0.48f)),
                size = Size(width * 0.34f, height * 0.34f),
                cornerRadius = CornerRadius(width * 0.08f, width * 0.08f),
                style = stroke,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWorkflowGlyph(
    color: Color,
    width: Float,
    height: Float,
    stroke: Stroke,
) {
    val leftTop = Offset(width * 0.2f, height * 0.22f)
    val right = Offset(width * 0.82f, height * 0.5f)
    val leftBottom = Offset(width * 0.2f, height * 0.78f)
    drawLine(color, leftTop, right, stroke.width, StrokeCap.Round)
    drawLine(color, leftBottom, right, stroke.width, StrokeCap.Round)
    listOf(leftTop, leftBottom, right).forEach { center ->
        drawCircle(color = color, radius = width * 0.13f, center = center, style = stroke)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVoiceGlyph(
    color: Color,
    width: Float,
    height: Float,
    strokeWidth: Float,
) {
    val heights = listOf(0.3f, 0.62f, 0.86f, 0.48f)
    heights.forEachIndexed { index, fraction ->
        val x = width * (0.2f + index * 0.2f)
        val half = height * fraction * 0.5f
        drawLine(color, Offset(x, height * 0.5f - half), Offset(x, height * 0.5f + half), strokeWidth, StrokeCap.Round)
    }
}

private const val THEME_SYSTEM = 0
private const val THEME_LIGHT = 1
private const val THEME_DARK = 2
