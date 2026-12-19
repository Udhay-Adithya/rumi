package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class StreamStatusBannerTest {
    @Test
    fun rendersLabelMessageAndLiveRegionForEveryState() =
        runComposeUiTest {
            var state by mutableStateOf(StreamConnectionState.Connected)
            setContent {
                RumiTheme {
                    StreamStatusBanner(state = state)
                }
            }

            val expectedStates =
                listOf(
                    Triple(StreamConnectionState.Connected, "Connected", "Connected"),
                    Triple(StreamConnectionState.Reconnecting, "Reconnecting", "Reconnecting..."),
                    Triple(StreamConnectionState.Offline, "Offline", "You are offline"),
                    Triple(StreamConnectionState.RateLimited, "Rate limited", "Rate limited"),
                    Triple(StreamConnectionState.Paused, "Paused", "Stream paused"),
                )
            for ((connectionState, label, message) in expectedStates) {
                runOnIdle { state = connectionState }
                waitForIdle()
                onNodeWithContentDescription("Stream status: $label")
                    .assertIsDisplayed()
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, label))
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
                onNodeWithText(message).assertIsDisplayed()
            }
        }

    @Test
    fun retryAppearsOnlyForRetryableStatesWhenCallbackIsProvided() =
        runComposeUiTest {
            var state by mutableStateOf(StreamConnectionState.Offline)
            var retries = 0
            setContent {
                RumiTheme {
                    StreamStatusBanner(
                        state = state,
                        onRetry = { retries += 1 },
                    )
                }
            }

            onNodeWithText("Retry").assertIsDisplayed().performClick()
            waitForIdle()
            assertEquals(1, retries)

            runOnIdle { state = StreamConnectionState.Reconnecting }
            waitForIdle()
            onNodeWithText("Retry").assertIsDisplayed()

            runOnIdle { state = StreamConnectionState.RateLimited }
            waitForIdle()
            onNodeWithText("Retry").assertIsDisplayed()

            runOnIdle { state = StreamConnectionState.Connected }
            waitForIdle()
            onNodeWithText("Retry").assertDoesNotExist()

            runOnIdle { state = StreamConnectionState.Paused }
            waitForIdle()
            onNodeWithText("Retry").assertDoesNotExist()
        }

    @Test
    fun retryIsHiddenWithoutCallback() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    StreamStatusBanner(state = StreamConnectionState.Offline)
                }
            }

            onNodeWithText("You are offline").assertIsDisplayed()
            onNodeWithText("Retry").assertDoesNotExist()
        }

    @Test
    fun includesRetryAttemptAndSecondsInMessage() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    Column {
                        StreamStatusBanner(
                            state = StreamConnectionState.Reconnecting,
                            retryAttempt = 2,
                            retryInSeconds = 5,
                        )
                        StreamStatusBanner(
                            state = StreamConnectionState.Offline,
                            message = "Connection lost",
                            retryInSeconds = 10,
                        )
                        StreamStatusBanner(
                            state = StreamConnectionState.RateLimited,
                            retryAttempt = 3,
                        )
                    }
                }
            }

            onNodeWithText("Reconnecting... (attempt 2, retry in 5s)").assertIsDisplayed()
            onNodeWithText("Connection lost (retry in 10s)").assertIsDisplayed()
            onNodeWithText("Rate limited (attempt 3)").assertIsDisplayed()
        }

    @Test
    fun rendersWithoutAnimationWrapperWhenAnimationsAreDisabled() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    StreamStatusBanner(state = StreamConnectionState.Paused)
                }
            }

            onNodeWithContentDescription("Stream status: Paused").assertIsDisplayed()
            onNodeWithText("Stream paused").assertIsDisplayed()
        }
}
