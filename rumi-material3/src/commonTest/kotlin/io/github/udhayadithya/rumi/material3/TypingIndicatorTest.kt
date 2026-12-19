package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TypingIndicatorTest {
    @Test
    fun exposesLabelAsPoliteLiveRegionWithStaticDots() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    TypingIndicator()
                }
            }

            onNodeWithContentDescription("Assistant is typing")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }

    @Test
    fun supportsCustomLabel() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    TypingIndicator(label = "Agent is working")
                }
            }

            onNodeWithContentDescription("Agent is working").assertIsDisplayed()
            onNodeWithContentDescription("Assistant is typing").assertDoesNotExist()
        }

    @Test
    fun rendersWithAnimationsEnabled() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TypingIndicator()
                }
            }

            onNodeWithContentDescription("Assistant is typing")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }
}
