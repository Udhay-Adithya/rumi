package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class StreamingResponseTest {
    @Test
    fun streamingResponseExposesRespondingStateAndLiveRegion() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    StreamingResponse(
                        isStreaming = true,
                        content = { Text(text = "Partial answer") },
                        footer = { Text(text = "Footer slot") },
                    )
                }
            }

            onNodeWithContentDescription("Assistant response")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Responding"))
            onNodeWithText("Partial answer").assertIsDisplayed()
            onNodeWithText("Footer slot").assertIsDisplayed()
            onNodeWithText("Responding")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }

    @Test
    fun completedResponseExposesCompleteStateWithoutStatusLabel() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    StreamingResponse(
                        isStreaming = false,
                        content = { Text(text = "Final answer") },
                    )
                }
            }

            onNodeWithContentDescription("Assistant response")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Response complete"))
            onNodeWithText("Final answer").assertIsDisplayed()
            onNodeWithText("Responding").assertDoesNotExist()
        }
}
