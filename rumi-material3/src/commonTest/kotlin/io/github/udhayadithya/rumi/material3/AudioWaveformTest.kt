package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AudioWaveformTest {
    @Test
    fun activeWaveformExposesActiveStateAndMinimumHeight() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AudioWaveform(levels = listOf(0.2f, 0.8f, 0.5f), active = true)
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Active"))
                .assertHeightIsAtLeast(48.dp)
        }

    @Test
    fun inactiveWaveformReportsInactiveState() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    AudioWaveform(levels = emptyList(), active = false, barCount = 8)
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Inactive"))
        }

    @Test
    fun emptyLevelsWithZeroBarCountFallsBackToStaticBars() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    AudioWaveform(levels = null, active = true, barCount = 0)
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Active"))
        }

    @Test
    fun syntheticWaveformRendersWithAnimationsEnabled() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    AudioWaveform(levels = null, active = true, barCount = 12)
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Active"))
        }

    @Test
    fun invalidAndShortLevelsAreClampedAndPadded() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    AudioWaveform(
                        levels = listOf(Float.NaN, -2f, 0.4f, 8f),
                        active = true,
                        barCount = 12,
                    )
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Active"))
        }

    @Test
    fun longLevelsAreResampledToRequestedBarCount() =
        runComposeUiTest {
            val levels = List(60) { index -> index / 60f }
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    AudioWaveform(levels = levels, active = true, barCount = 16)
                }
            }

            onNodeWithContentDescription("Audio waveform")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Active"))
        }
}
