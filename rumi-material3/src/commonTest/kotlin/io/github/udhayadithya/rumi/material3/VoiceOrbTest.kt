package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.RumiConfig
import io.github.udhayadithya.rumi.core.VoicePhase
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class VoiceOrbTest {
    @Test
    fun rendersDefaultDescriptionAndPhaseState() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    VoiceOrb()
                }
            }

            onNodeWithContentDescription("Voice assistant, Listening")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Listening"))
        }

    @Test
    fun customDescriptionOverridesDefault() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    VoiceOrb(phase = VoicePhase.Speaking, contentDescription = "Dictation orb")
                }
            }

            onNodeWithContentDescription("Dictation orb")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Speaking"))
            onNodeWithContentDescription("Voice assistant, Speaking").assertDoesNotExist()
        }

    @Test
    fun clickableOrbExposesButtonRoleAndInvokesCallback() =
        runComposeUiTest {
            var clicks = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    VoiceOrb(
                        phase = VoicePhase.Listening,
                        onClick = { clicks += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Voice assistant, Listening")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            runOnIdle { assertEquals(1, clicks) }
        }

    @Test
    fun nonClickableOrbKeepsDescriptionWithoutButtonSemantics() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceOrb(phase = VoicePhase.Thinking, inputLevel = 0.6f)
                }
            }

            onNodeWithContentDescription("Voice assistant, Thinking")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Thinking"))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        }

    @Test
    fun errorPhaseUsesUnavailableLabel() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceOrb(phase = VoicePhase.Error, outputLevel = 1f)
                }
            }

            onNodeWithContentDescription("Voice assistant, Unavailable")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Unavailable"))
        }

    @Test
    fun idlePhaseUsesReadyLabel() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    VoiceOrb(phase = VoicePhase.Idle)
                }
            }

            onNodeWithContentDescription("Voice assistant, Ready")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready"))
        }

    @Test
    fun smallSizeIsClampedToMinimumTouchTarget() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    VoiceOrb(
                        phase = VoicePhase.Idle,
                        size = 24.dp,
                        onClick = {},
                    )
                }
            }

            onNodeWithContentDescription("Voice assistant, Ready")
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
}
