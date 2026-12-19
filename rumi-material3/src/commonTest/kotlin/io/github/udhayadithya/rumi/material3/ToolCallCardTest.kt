package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.MessagePart
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ToolCallCardTest {
    @Test
    fun rendersHeaderAndTogglesDetails() =
        runComposeUiTest {
            val call =
                MessagePart.ToolCall(
                    id = "search-1",
                    name = "search",
                    input = """{"q":"rumi"}""",
                    output = "3 results",
                    status = ActivityStatus.Completed,
                    durationMillis = 1200,
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    ToolCallCard(toolCall = call)
                }
            }

            onNodeWithContentDescription("Tool call: search, Done")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("search").assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            onNodeWithText("1.2s").assertIsDisplayed()
            onNodeWithText("Input").assertDoesNotExist()

            onNodeWithContentDescription("Tool call: search, Done").performClick()
            onNodeWithContentDescription("Tool call: search, Done")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("Input").assertIsDisplayed()
            onNodeWithText("""{"q":"rumi"}""").assertIsDisplayed()
            onNodeWithText("Output").assertIsDisplayed()
            onNodeWithText("3 results").assertIsDisplayed()

            onNodeWithContentDescription("Tool call: search, Done").performClick()
            onNodeWithText("3 results").assertDoesNotExist()
        }

    @Test
    fun showsErrorDetailsAndInvokesCallback() =
        runComposeUiTest {
            val call =
                MessagePart.ToolCall(
                    id = "fetch-1",
                    name = "fetch",
                    error = "Connection refused",
                    status = ActivityStatus.Failed,
                )
            var expanded: Boolean? = null
            setContent {
                RumiTheme(config = testConfig()) {
                    ToolCallCard(
                        toolCall = call,
                        initiallyExpanded = true,
                        onExpandedChange = { expanded = it },
                    )
                }
            }

            onNodeWithContentDescription("Tool call: fetch, Failed")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("Error").assertIsDisplayed()
            onNodeWithText("Connection refused").assertIsDisplayed()

            onNodeWithContentDescription("Tool call: fetch, Failed").performClick()
            onNodeWithText("Connection refused").assertDoesNotExist()
            runOnIdle { assertEquals(false, expanded) }
        }

    @Test
    fun mapsEveryStatusToItsLabel() =
        runComposeUiTest {
            val statuses =
                listOf(
                    ActivityStatus.Pending to "Queued",
                    ActivityStatus.InProgress to "Running",
                    ActivityStatus.WaitingForInput to "Waiting for input",
                    ActivityStatus.Completed to "Done",
                    ActivityStatus.Failed to "Failed",
                    ActivityStatus.Cancelled to "Cancelled",
                    ActivityStatus.Skipped to "Skipped",
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    Column {
                        statuses.forEachIndexed { index, (status, _) ->
                            ToolCallCard(
                                toolCall =
                                    MessagePart.ToolCall(
                                        id = "call-$index",
                                        name = "tool_$index",
                                        status = status,
                                    ),
                            )
                        }
                    }
                }
            }

            statuses.forEachIndexed { index, (_, label) ->
                onNodeWithContentDescription("Tool call: tool_$index, $label").assertIsDisplayed()
                onNodeWithText(label).assertIsDisplayed()
            }
        }

    @Test
    fun customSlotsReplaceTextSections() =
        runComposeUiTest {
            val call =
                MessagePart.ToolCall(
                    id = "code-1",
                    name = "code",
                    input = "raw input",
                    output = "raw output",
                    status = ActivityStatus.Completed,
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    ToolCallCard(
                        toolCall = call,
                        initiallyExpanded = true,
                        inputContent = { Text(text = "Custom input") },
                        outputContent = { Text(text = "Custom output") },
                    )
                }
            }

            onNodeWithText("Custom input").assertIsDisplayed()
            onNodeWithText("Custom output").assertIsDisplayed()
            onNodeWithText("raw input").assertDoesNotExist()
            onNodeWithText("raw output").assertDoesNotExist()
        }

    private fun testConfig(): RumiConfig = RumiConfig(animationsEnabled = false, hapticsEnabled = false)
}
