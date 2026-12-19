package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ReasoningAccordionTest {
    @Test
    fun togglesExpandedStateAndInvokesCallback() =
        runComposeUiTest {
            val changes = mutableListOf<Boolean>()
            setContent {
                RumiTheme(config = testConfig()) {
                    ReasoningAccordion(
                        text = "Step one then step two",
                        onExpandedChange = { changes += it },
                    )
                }
            }

            onNodeWithText("Reasoning")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("Step one then step two").assertDoesNotExist()

            onNodeWithText("Reasoning").performClick()
            onNodeWithText("Step one then step two").assertIsDisplayed()
            onNodeWithText("Reasoning")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))

            onNodeWithText("Reasoning").performClick()
            onNodeWithText("Step one then step two").assertDoesNotExist()
            onNodeWithText("Reasoning")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            runOnIdle { assertEquals(listOf(true, false), changes) }
        }

    @Test
    fun showsThinkingSummaryForActiveStatuses() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = testConfig()) {
                    Column {
                        ReasoningAccordion(
                            text = "Pending trace",
                            title = "Pending step",
                            status = ActivityStatus.Pending,
                            durationMillis = 900,
                        )
                        ReasoningAccordion(
                            text = "Running trace",
                            title = "Running step",
                            status = ActivityStatus.InProgress,
                        )
                    }
                }
            }

            onNodeWithText("Pending step").assertIsDisplayed()
            onNodeWithText("Running step").assertIsDisplayed()
            onAllNodesWithText("Thinking").assertCountEquals(2)
            onNodeWithText("Thought for").assertDoesNotExist()
        }

    @Test
    fun showsFormattedDurationSummaries() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = testConfig()) {
                    Column {
                        ReasoningAccordion(
                            text = "Short trace",
                            title = "Short step",
                            status = ActivityStatus.Completed,
                            durationMillis = 1200,
                        )
                        ReasoningAccordion(
                            text = "Long trace",
                            title = "Long step",
                            status = ActivityStatus.Completed,
                            durationMillis = 125000,
                        )
                    }
                }
            }

            onNodeWithText("Thought for 1.2s").assertIsDisplayed()
            onNodeWithText("Thought for 2m 5s").assertIsDisplayed()
        }

    @Test
    fun fallsBackToStatusLabelsWithoutDuration() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = testConfig()) {
                    Column {
                        ReasoningAccordion(
                            text = "Done trace",
                            title = "Done step",
                            status = ActivityStatus.Completed,
                        )
                        ReasoningAccordion(
                            text = "Failed trace",
                            title = "Failed step",
                            status = ActivityStatus.Failed,
                        )
                    }
                }
            }

            onNodeWithText("Completed").assertIsDisplayed()
            onNodeWithText("Failed").assertIsDisplayed()
        }

    @Test
    fun rendersCustomContentSlotWhenInitiallyExpanded() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = testConfig()) {
                    ReasoningAccordion(
                        text = "Fallback reasoning",
                        initiallyExpanded = true,
                        content = { Text(text = "Custom reasoning body") },
                    )
                }
            }

            onNodeWithText("Reasoning")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("Custom reasoning body").assertIsDisplayed()
            onNodeWithText("Fallback reasoning").assertDoesNotExist()
        }

    private fun testConfig(): RumiConfig = RumiConfig(animationsEnabled = false, hapticsEnabled = false)
}
