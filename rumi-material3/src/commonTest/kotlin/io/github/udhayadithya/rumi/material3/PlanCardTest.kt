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
import io.github.udhayadithya.rumi.core.PlanStep
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PlanCardTest {
    @Test
    fun rendersSummaryProgressAndStepStatuses() =
        runComposeUiTest {
            val steps =
                listOf(
                    PlanStep(
                        id = "1",
                        title = "Inspect repository",
                        description = "Read the project layout",
                        status = ActivityStatus.Completed,
                    ),
                    PlanStep(
                        id = "2",
                        title = "Draft changes",
                        description = "Update the parser",
                        status = ActivityStatus.InProgress,
                    ),
                    PlanStep(id = "3", title = "Ask for review", status = ActivityStatus.WaitingForInput),
                    PlanStep(id = "4", title = "Run checks", status = ActivityStatus.Pending),
                )
            setContent {
                RumiTheme {
                    PlanCard(steps = steps)
                }
            }

            onNodeWithText("Plan").assertIsDisplayed()
            onNodeWithText("1 of 4 done").assertIsDisplayed()
            onNodeWithText("Inspect repository").assertIsDisplayed()
            onNodeWithText("Read the project layout").assertIsDisplayed()
            onNodeWithText("In progress").assertIsDisplayed()
            onNodeWithText("Waiting for input").assertIsDisplayed()
            onNodeWithText("Pending").assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.25f, 0f..1f))).assertExists()
        }

    @Test
    fun headerTogglesExpansionAndReportsChanges() =
        runComposeUiTest {
            val steps = listOf(PlanStep(id = "1", title = "First step", status = ActivityStatus.Pending))
            val changes = mutableListOf<Boolean>()
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    PlanCard(
                        steps = steps,
                        title = "Release plan",
                        initiallyExpanded = true,
                        onExpandedChange = { expanded -> changes += expanded },
                    )
                }
            }

            onNodeWithText("Release plan")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("First step").assertIsDisplayed()

            onNodeWithText("Release plan").performClick()
            waitForIdle()
            onNodeWithText("Release plan")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("First step").assertDoesNotExist()

            onNodeWithText("Release plan").performClick()
            waitForIdle()
            onNodeWithText("First step").assertIsDisplayed()
            assertEquals(listOf(false, true), changes)
        }

    @Test
    fun initiallyCollapsedPlanHidesStepsUntilExpanded() =
        runComposeUiTest {
            val steps = listOf(PlanStep(id = "1", title = "Hidden step"))
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    PlanCard(
                        steps = steps,
                        initiallyExpanded = false,
                    )
                }
            }

            onNodeWithText("0 of 1 done").assertIsDisplayed()
            onNodeWithText("Plan")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("Hidden step").assertDoesNotExist()

            onNodeWithText("Plan").performClick()
            waitForIdle()
            onNodeWithText("Hidden step").assertIsDisplayed()
        }

    @Test
    fun stepRowsInvokeCallbackAndDescribeStatusWhenClickable() =
        runComposeUiTest {
            val steps =
                listOf(
                    PlanStep(
                        id = "review",
                        title = "Review diff",
                        description = "Check changed files",
                        status = ActivityStatus.WaitingForInput,
                    ),
                    PlanStep(id = "ship", title = "Publish build", status = ActivityStatus.Failed),
                )
            val clicked = mutableListOf<PlanStep>()
            setContent {
                RumiTheme {
                    PlanCard(
                        steps = steps,
                        onStepClick = { step -> clicked += step },
                    )
                }
            }

            onNodeWithContentDescription("Review diff, Check changed files, Waiting for input")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            waitForIdle()

            assertEquals(listOf(steps.first()), clicked)
            onNodeWithContentDescription("Publish build, Failed").assertIsDisplayed()
        }

    @Test
    fun rowsAreNotClickableWithoutStepCallback() =
        runComposeUiTest {
            val step = PlanStep(id = "solo", title = "Solo step", status = ActivityStatus.Pending)
            setContent {
                RumiTheme {
                    PlanCard(steps = listOf(step))
                }
            }

            onNodeWithText("Solo step").assertIsDisplayed()
            onNode(hasText("Solo step").and(hasClickAction())).assertDoesNotExist()
        }
}
