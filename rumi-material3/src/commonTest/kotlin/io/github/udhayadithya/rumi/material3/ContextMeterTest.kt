package io.github.udhayadithya.rumi.material3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ContextUsage
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ContextMeterTest {
    @Test
    fun rendersNormalUsageWithFormattedTokensAndMergedSemantics() =
        runComposeUiTest {
            val usage = ContextUsage(usedTokens = 32000, capacityTokens = 128000)
            setContent {
                RumiTheme {
                    ContextMeter(usage = usage)
                }
            }

            onNodeWithContentDescription("Context window: 25 percent used, 96000 tokens remaining")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Normal"))
                .assertRangeInfoEquals(ProgressBarRangeInfo(0.25f, 0f..1f))
            onNodeWithText("Context window").assertIsDisplayed()
            onNodeWithText("25% used").assertIsDisplayed()
            onNodeWithText("32k of 128k tokens").assertIsDisplayed()
            onNodeWithText("96k remaining").assertIsDisplayed()
        }

    @Test
    fun updatesStateDescriptionAtWarningAndCriticalLevels() =
        runComposeUiTest {
            var usage by mutableStateOf(ContextUsage(usedTokens = 80000, capacityTokens = 100000))
            setContent {
                RumiTheme {
                    ContextMeter(usage = usage)
                }
            }

            onNodeWithContentDescription("Context window: 80 percent used, 20000 tokens remaining")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Near limit"))
                .assertRangeInfoEquals(ProgressBarRangeInfo(0.8f, 0f..1f))
            onNodeWithText("80% used").assertIsDisplayed()

            runOnIdle { usage = ContextUsage(usedTokens = 95000, capacityTokens = 100000) }
            waitForIdle()

            onNodeWithContentDescription("Context window: 95 percent used, 5000 tokens remaining")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Context limit reached"))
                .assertRangeInfoEquals(ProgressBarRangeInfo(0.95f, 0f..1f))
            onNodeWithText("95% used").assertIsDisplayed()
        }

    @Test
    fun formatsSmallValuesExactlyAndRoundsThousands() =
        runComposeUiTest {
            val usage = ContextUsage(usedTokens = 500, capacityTokens = 1500)
            setContent {
                RumiTheme {
                    ContextMeter(
                        usage = usage,
                        title = "Memory",
                    )
                }
            }

            onNodeWithContentDescription("Memory: 33 percent used, 1000 tokens remaining").assertIsDisplayed()
            onNodeWithText("500 of 1.5k tokens").assertIsDisplayed()
            onNodeWithText("1k remaining").assertIsDisplayed()
            onNodeWithText("33% used").assertIsDisplayed()
        }
}
