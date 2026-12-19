package io.github.udhayadithya.rumi.material3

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
import io.github.udhayadithya.rumi.core.VoicePhase
import io.github.udhayadithya.rumi.core.VoiceSessionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class VoiceSessionBarTest {
    @Test
    fun rendersPhaseElapsedTitleAndTranscriptWithLiveRegion() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceSessionBar(
                        status =
                            VoiceSessionStatus(
                                phase = VoicePhase.Listening,
                                elapsedSeconds = 65,
                                title = "Support call",
                                transcript = "How can I help?",
                            ),
                    )
                }
            }

            onNodeWithContentDescription("Voice session: Listening")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Listening"))
            onNodeWithText("Support call").assertIsDisplayed()
            onNodeWithText("Listening").assertIsDisplayed()
            onNodeWithText("01:05").assertIsDisplayed()
            onNodeWithText("How can I help?").assertIsDisplayed()
            onNodeWithText("Listening", useUnmergedTree = true)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        }

    @Test
    fun defaultIdleStateShowsReadyWithoutElapsedOrStartAction() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    VoiceSessionBar()
                }
            }

            onNodeWithContentDescription("Voice session: Ready")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready"))
            onNodeWithText("Voice session").assertIsDisplayed()
            onNodeWithText("Ready").assertIsDisplayed()
            onNodeWithText("00:00").assertDoesNotExist()
            onNodeWithContentDescription("Start session").assertDoesNotExist()
        }

    @Test
    fun barTitleUsedWhenStatusTitleIsAbsent() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    VoiceSessionBar(status = VoiceSessionStatus(), title = "Assistant bar")
                }
            }

            onNodeWithText("Assistant bar").assertIsDisplayed()
            onNodeWithText("Voice session").assertDoesNotExist()
        }

    @Test
    fun statusTitleWinsOverBarTitle() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    VoiceSessionBar(
                        status = VoiceSessionStatus(title = "Status title"),
                        title = "Bar title",
                    )
                }
            }

            onNodeWithText("Status title").assertIsDisplayed()
            onNodeWithText("Bar title").assertDoesNotExist()
        }

    @Test
    fun idleStartActionInvokesCallback() =
        runComposeUiTest {
            var starts = 0
            setContent {
                RumiTheme {
                    VoiceSessionBar(
                        status = VoiceSessionStatus(phase = VoicePhase.Idle),
                        onStart = { starts += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Start session")
                .assertIsDisplayed()
                .performClick()
            runOnIdle { assertEquals(1, starts) }
        }

    @Test
    fun endedStateShowsElapsedTimeAndStartAction() =
        runComposeUiTest {
            var starts = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceSessionBar(
                        status = VoiceSessionStatus(phase = VoicePhase.Ended, elapsedSeconds = 12),
                        onStart = { starts += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Voice session: Ended").assertIsDisplayed()
            onNodeWithText("00:12").assertIsDisplayed()
            onNodeWithContentDescription("Start session").assertIsDisplayed().performClick()
            runOnIdle { assertEquals(1, starts) }
        }

    @Test
    fun activeSessionMuteAndEndInvokeCallbacks() =
        runComposeUiTest {
            var muteToggles = 0
            var ends = 0
            setContent {
                RumiTheme {
                    VoiceSessionBar(
                        status = VoiceSessionStatus(phase = VoicePhase.Listening, elapsedSeconds = 5),
                        onToggleMute = { muteToggles += 1 },
                        onEnd = { ends += 1 },
                    )
                }
            }

            onNodeWithText("00:05").assertIsDisplayed()
            onNodeWithContentDescription("Mute").assertIsDisplayed().performClick()
            onNodeWithContentDescription("End session").assertIsDisplayed().performClick()
            runOnIdle {
                assertEquals(1, muteToggles)
                assertEquals(1, ends)
            }
        }

    @Test
    fun mutedPhaseShowsUnmuteAction() =
        runComposeUiTest {
            var muteToggles = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceSessionBar(
                        status = VoiceSessionStatus(phase = VoicePhase.Muted),
                        onToggleMute = { muteToggles += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Voice session: Muted").assertIsDisplayed()
            onNodeWithText("Unmute").assertIsDisplayed()
            onNodeWithText("Mute").assertDoesNotExist()
            onNodeWithContentDescription("Unmute")
                .assertIsDisplayed()
                .performClick()
            runOnIdle { assertEquals(1, muteToggles) }
        }

    @Test
    fun errorPhaseShowsErrorMessageAndRetryAction() =
        runComposeUiTest {
            var retries = 0
            var starts = 0
            var ends = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceSessionBar(
                        status =
                            VoiceSessionStatus(
                                phase = VoicePhase.Error,
                                errorMessage = "Microphone access denied",
                                transcript = "Ignored transcript",
                            ),
                        onStart = { starts += 1 },
                        onEnd = { ends += 1 },
                        onRetry = { retries += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Voice session: Unavailable")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Unavailable"))
            onNodeWithText("Microphone access denied").assertIsDisplayed()
            onNodeWithText("Ignored transcript").assertDoesNotExist()
            onNodeWithContentDescription("Start session").assertDoesNotExist()
            onNodeWithContentDescription("End session").assertDoesNotExist()
            onNodeWithContentDescription("Retry")
                .assertIsDisplayed()
                .performClick()
            runOnIdle {
                assertEquals(1, retries)
                assertEquals(0, starts)
                assertEquals(0, ends)
            }
        }

    @Test
    fun activeSessionHidesActionsWhenCallbacksAreMissing() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceSessionBar(status = VoiceSessionStatus(phase = VoicePhase.Speaking))
                }
            }

            onNodeWithContentDescription("Voice session: Speaking").assertIsDisplayed()
            onNodeWithContentDescription("Mute").assertDoesNotExist()
            onNodeWithContentDescription("End session").assertDoesNotExist()
        }
}
