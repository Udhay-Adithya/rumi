package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.TaskItem
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TaskQueueTest {
    @Test
    fun rendersTasksCountBadgeAndProgress() =
        runComposeUiTest {
            val tasks =
                listOf(
                    TaskItem(
                        id = "fetch",
                        title = "Fetch records",
                        description = "Download the latest export",
                        status = ActivityStatus.InProgress,
                        progress = 0.4f,
                        meta = "network",
                    ),
                    TaskItem(
                        id = "summarize",
                        title = "Summarize findings",
                        status = ActivityStatus.Completed,
                        progress = 2f,
                    ),
                )
            setContent {
                RumiTheme {
                    TaskQueue(tasks = tasks)
                }
            }

            onNodeWithText("Tasks").assertIsDisplayed()
            onNodeWithContentDescription("2 tasks").assertIsDisplayed()
            onNodeWithText("Fetch records").assertIsDisplayed()
            onNodeWithText("network").assertIsDisplayed()
            onNodeWithText("Download the latest export").assertIsDisplayed()
            onNodeWithText("In progress").assertIsDisplayed()
            onNodeWithText("Summarize findings").assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.4f, 0f..1f))).assertExists()
            onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(1f, 0f..1f))).assertExists()
        }

    @Test
    fun emptyQueueShowsEmptyTextAndZeroCount() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TaskQueue(
                        tasks = emptyList(),
                        title = "Queue",
                        emptyText = "Nothing queued",
                    )
                }
            }

            onNodeWithText("Queue").assertIsDisplayed()
            onNodeWithText("Nothing queued").assertIsDisplayed()
            onNodeWithContentDescription("0 tasks").assertIsDisplayed()
        }

    @Test
    fun clickableTaskRowInvokesCallbackWithAccessibleDescription() =
        runComposeUiTest {
            val task =
                TaskItem(
                    id = "upload",
                    title = "Upload report",
                    status = ActivityStatus.WaitingForInput,
                    progress = 0.4f,
                    meta = "awaiting review",
                )
            val clicked = mutableListOf<TaskItem>()
            setContent {
                RumiTheme {
                    TaskQueue(
                        tasks = listOf(task),
                        onTaskClick = { selected -> clicked += selected },
                    )
                }
            }

            onNodeWithContentDescription("1 task").assertIsDisplayed()
            onNodeWithContentDescription("Upload report, Waiting for input, awaiting review, 40% complete")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            waitForIdle()

            assertEquals(listOf(task), clicked)
        }

    @Test
    fun taskRowIsNotClickableWithoutCallback() =
        runComposeUiTest {
            val task = TaskItem(id = "plain", title = "Plain task", status = ActivityStatus.Pending)
            setContent {
                RumiTheme {
                    TaskQueue(tasks = listOf(task))
                }
            }

            onNodeWithText("Plain task").assertIsDisplayed()
            onNode(hasText("Plain task").and(hasClickAction())).assertDoesNotExist()
        }
}
