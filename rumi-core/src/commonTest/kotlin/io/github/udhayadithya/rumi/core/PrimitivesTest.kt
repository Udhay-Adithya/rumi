package io.github.udhayadithya.rumi.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PrimitivesTest {
    @Test
    fun pulseReturnsMaxAlphaWhenAnimationsAreDisabled() =
        runComposeUiTest {
            var observed = 0f
            setContent {
                CompositionLocalProvider(LocalRumiConfig provides RumiConfig(animationsEnabled = false)) {
                    observed = rememberPulseAlpha(minAlpha = 0.3f, maxAlpha = 0.9f)
                }
            }

            runOnIdle {
                assertEquals(0.9f, observed)
            }
        }

    @Test
    fun pulseStaysWithinBoundsWhileAnimating() =
        runComposeUiTest {
            var observed = 0f
            setContent {
                observed = rememberPulseAlpha(minAlpha = 0.3f, maxAlpha = 0.9f, durationMillis = 500)
            }

            runOnIdle {
                assertTrue(observed in 0.3f..0.9f, "pulse alpha was $observed")
            }
        }

    @Test
    fun shimmerAndCursorRenderWithSemanticsClearedOnCursor() =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalRumiConfig provides RumiConfig(animationsEnabled = false)) {
                    val brush = rememberShimmerBrush(color = Color.Gray)
                    Box(
                        modifier =
                            Modifier
                                .size(80.dp)
                                .background(brush)
                                .testTag("shimmer"),
                    )
                    StreamingCursor(modifier = Modifier.testTag("cursor"))
                }
            }

            onNodeWithTag("shimmer").assertIsDisplayed()
            onNodeWithTag("cursor").assertExists()
        }
}
