@file:Suppress("MatchingDeclarationName")

package io.github.udhayadithya.rumi.material3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.LocalRumiConfig

/** Connection state displayed by [StreamStatusBanner]. */
public enum class StreamConnectionState { Connected, Reconnecting, Offline, RateLimited, Paused }

private val BannerHorizontalPadding = 16.dp
private val BannerVerticalPadding = 12.dp
private val BannerSpacing = 12.dp
private val StatusDotSize = 10.dp
private val RetryMinSize = 48.dp
private val RetryHorizontalPadding = 8.dp

private const val DOT_RADIUS_DIVISOR = 2f
private const val CONNECTED_LABEL = "Connected"
private const val RECONNECTING_LABEL = "Reconnecting"
private const val OFFLINE_LABEL = "Offline"
private const val RATE_LIMITED_LABEL = "Rate limited"
private const val PAUSED_LABEL = "Paused"
private const val CONNECTED_MESSAGE = "Connected"
private const val RECONNECTING_MESSAGE = "Reconnecting..."
private const val OFFLINE_MESSAGE = "You are offline"
private const val RATE_LIMITED_MESSAGE = "Rate limited"
private const val PAUSED_MESSAGE = "Stream paused"
private const val RETRY_LABEL = "Retry"
private const val ATTEMPT_PREFIX = "attempt "
private const val RETRY_IN_PREFIX = "retry in "
private const val SECONDS_SUFFIX = "s"
private const val MIN_ATTEMPT = 1
private const val MIN_SECONDS = 0

/**
 * Status banner for a streaming response connection.
 *
 * The banner exposes a polite live region with a state description so status changes are announced. A retry action is
 * shown for retryable states when [onRetry] is provided.
 */
@Suppress("LongParameterList")
@Composable
public fun StreamStatusBanner(
    state: StreamConnectionState,
    modifier: Modifier = Modifier,
    message: String? = null,
    retryAttempt: Int? = null,
    retryInSeconds: Int? = null,
    onRetry: (() -> Unit)? = null,
) {
    val spec = bannerSpec(state, message, retryAttempt, retryInSeconds, MaterialTheme.colorScheme)
    val animationsEnabled = LocalRumiConfig.current.animationsEnabled
    if (animationsEnabled) {
        AnimatedVisibility(
            visible = true,
            modifier = modifier,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            BannerContent(spec = spec, onRetry = onRetry)
        }
    } else {
        BannerContent(spec = spec, onRetry = onRetry, modifier = modifier)
    }
}

@Composable
private fun BannerContent(
    spec: BannerSpec,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalRumiConfig.current.hapticsEnabled
    val hapticFeedback = LocalHapticFeedback.current
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = "Stream status: ${spec.label}"
                    stateDescription = spec.label
                    liveRegion = LiveRegionMode.Polite
                },
        shape = MaterialTheme.shapes.large,
        color = spec.containerColor,
        contentColor = spec.contentColor,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BannerHorizontalPadding, vertical = BannerVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerSpacing),
        ) {
            Canvas(modifier = Modifier.size(StatusDotSize).clearAndSetSemantics {}) {
                drawCircle(color = spec.dotColor, radius = size.minDimension / DOT_RADIUS_DIVISOR)
            }
            Text(
                text = spec.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (spec.showRetry && onRetry != null) {
                TextButton(
                    onClick = {
                        if (hapticsEnabled) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onRetry()
                    },
                    modifier = Modifier.heightIn(min = RetryMinSize).widthIn(min = RetryMinSize),
                    contentPadding = PaddingValues(horizontal = RetryHorizontalPadding),
                    colors = ButtonDefaults.textButtonColors(contentColor = spec.contentColor),
                ) {
                    Text(text = RETRY_LABEL)
                }
            }
        }
    }
}

private fun bannerSpec(
    state: StreamConnectionState,
    message: String?,
    retryAttempt: Int?,
    retryInSeconds: Int?,
    colorScheme: ColorScheme,
): BannerSpec {
    val label = stateLabel(state)
    val baseMessage = message?.takeIf { it.isNotBlank() } ?: defaultMessage(state)
    val colors = stateColors(state, colorScheme)
    return BannerSpec(
        label = label,
        message = messageWithRetryDetails(baseMessage, retryAttempt, retryInSeconds),
        containerColor = colors.container,
        contentColor = colors.content,
        dotColor = colors.dot,
        showRetry = state != StreamConnectionState.Connected && state != StreamConnectionState.Paused,
    )
}

private fun stateColors(
    state: StreamConnectionState,
    colorScheme: ColorScheme,
): BannerColors =
    when (state) {
        StreamConnectionState.Connected ->
            BannerColors(
                container = colorScheme.tertiaryContainer,
                content = colorScheme.onTertiaryContainer,
                dot = colorScheme.tertiary,
            )
        StreamConnectionState.Reconnecting ->
            BannerColors(
                container = colorScheme.secondaryContainer,
                content = colorScheme.onSecondaryContainer,
                dot = colorScheme.secondary,
            )
        StreamConnectionState.Offline ->
            BannerColors(
                container = colorScheme.errorContainer,
                content = colorScheme.onErrorContainer,
                dot = colorScheme.error,
            )
        StreamConnectionState.RateLimited ->
            BannerColors(
                container = colorScheme.errorContainer,
                content = colorScheme.onErrorContainer,
                dot = colorScheme.error,
            )
        StreamConnectionState.Paused ->
            BannerColors(
                container = colorScheme.surfaceVariant,
                content = colorScheme.onSurfaceVariant,
                dot = colorScheme.outline,
            )
    }

private fun stateLabel(state: StreamConnectionState): String =
    when (state) {
        StreamConnectionState.Connected -> CONNECTED_LABEL
        StreamConnectionState.Reconnecting -> RECONNECTING_LABEL
        StreamConnectionState.Offline -> OFFLINE_LABEL
        StreamConnectionState.RateLimited -> RATE_LIMITED_LABEL
        StreamConnectionState.Paused -> PAUSED_LABEL
    }

private fun defaultMessage(state: StreamConnectionState): String =
    when (state) {
        StreamConnectionState.Connected -> CONNECTED_MESSAGE
        StreamConnectionState.Reconnecting -> RECONNECTING_MESSAGE
        StreamConnectionState.Offline -> OFFLINE_MESSAGE
        StreamConnectionState.RateLimited -> RATE_LIMITED_MESSAGE
        StreamConnectionState.Paused -> PAUSED_MESSAGE
    }

private fun messageWithRetryDetails(
    baseMessage: String,
    retryAttempt: Int?,
    retryInSeconds: Int?,
): String {
    val details =
        buildList {
            if (retryAttempt != null) {
                add("$ATTEMPT_PREFIX${retryAttempt.coerceAtLeast(MIN_ATTEMPT)}")
            }
            if (retryInSeconds != null) {
                val seconds = retryInSeconds.coerceAtLeast(MIN_SECONDS)
                add("$RETRY_IN_PREFIX$seconds$SECONDS_SUFFIX")
            }
        }
    return if (details.isEmpty()) baseMessage else "$baseMessage (${details.joinToString(", ")})"
}

private data class BannerSpec(
    val label: String,
    val message: String,
    val containerColor: Color,
    val contentColor: Color,
    val dotColor: Color,
    val showRetry: Boolean,
)

private data class BannerColors(
    val container: Color,
    val content: Color,
    val dot: Color,
)
