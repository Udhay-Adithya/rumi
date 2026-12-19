package io.github.udhayadithya.rumi.material3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ApprovalDecision
import io.github.udhayadithya.rumi.core.ApprovalRequest
import io.github.udhayadithya.rumi.core.ApprovalRisk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ApprovalCardTest {
    @Test
    fun pendingApprovalShowsDetailsAndInvokesApproveAndDeny() =
        runComposeUiTest {
            val request =
                ApprovalRequest(
                    id = "req-1",
                    title = "Run database migration",
                    summary = "Applies pending schema changes.",
                    details = "ALTER TABLE users ADD COLUMN role TEXT",
                    risk = ApprovalRisk.High,
                    toolName = "database",
                )
            val decisions = mutableListOf<Pair<ApprovalDecision, ApprovalRequest>>()
            setContent {
                RumiTheme {
                    ApprovalCard(
                        request = request,
                        onDecision = { decision, resolvedRequest ->
                            decisions += decision to resolvedRequest
                        },
                    )
                }
            }

            onNodeWithContentDescription("Approval required: Run database migration")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pending"))
            onNodeWithText("Run database migration").assertIsDisplayed().assert(isHeading())
            onNodeWithText("database").assertIsDisplayed()
            onNodeWithText("High").assertIsDisplayed()
            onNodeWithText("Applies pending schema changes.").assertIsDisplayed()
            onNodeWithText("ALTER TABLE users ADD COLUMN role TEXT").assertIsDisplayed()
            onAllNodesWithText("Always allow").assertCountEquals(0)

            onNodeWithText("Approve").assertIsEnabled().performClick()
            onNodeWithText("Deny").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(
                listOf(
                    ApprovalDecision.Approve to request,
                    ApprovalDecision.Deny to request,
                ),
                decisions,
            )
        }

    @Test
    fun allowAlwaysUsesCustomLabelsAndMapsToApproveAlways() =
        runComposeUiTest {
            val request =
                ApprovalRequest(
                    id = "req-2",
                    title = "Delete temporary files",
                    risk = ApprovalRisk.Low,
                    approveLabel = "Allow once",
                    rejectLabel = "Skip",
                    allowAlways = true,
                )
            val decisions = mutableListOf<ApprovalDecision>()
            setContent {
                RumiTheme {
                    ApprovalCard(
                        request = request,
                        onDecision = { decision, _ -> decisions += decision },
                    )
                }
            }

            onNodeWithText("Low").assertIsDisplayed()
            onNodeWithText("Allow once").assertIsDisplayed()
            onNodeWithText("Skip").assertIsDisplayed()
            onNodeWithText("Always allow").assertIsEnabled().performClick()
            onNodeWithText("Skip").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(
                listOf(ApprovalDecision.ApproveAlways, ApprovalDecision.Deny),
                decisions,
            )
        }

    @Test
    fun resolvedApprovalShowsStatusAndHidesActions() =
        runComposeUiTest {
            var request by
                mutableStateOf(
                    ApprovalRequest(
                        id = "req-3",
                        title = "Send weekly report",
                        risk = ApprovalRisk.Medium,
                        allowAlways = true,
                        decision = ApprovalDecision.Approve,
                    ),
                )
            val decisions = mutableListOf<ApprovalDecision>()
            setContent {
                RumiTheme {
                    ApprovalCard(
                        request = request,
                        onDecision = { decision, _ -> decisions += decision },
                    )
                }
            }

            onNodeWithContentDescription("Approval resolved: Send weekly report").assertIsDisplayed()
            onNodeWithText("Approved").assertIsDisplayed()
            onNodeWithText("Approve").assertDoesNotExist()
            onNodeWithText("Deny").assertDoesNotExist()
            onNodeWithText("Always allow").assertDoesNotExist()
            onNodeWithContentDescription("Approval resolved: Send weekly report")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Approved"))

            runOnIdle { request = request.copy(decision = ApprovalDecision.ApproveAlways) }
            waitForIdle()
            onNodeWithText("Always allowed").assertIsDisplayed()
            onNodeWithText("Approved").assertDoesNotExist()
            onNodeWithText("Approve").assertDoesNotExist()

            runOnIdle { request = request.copy(decision = ApprovalDecision.Deny) }
            waitForIdle()
            onNodeWithText("Denied").assertIsDisplayed()
            onNodeWithText("Always allowed").assertDoesNotExist()
            onNodeWithText("Deny").assertDoesNotExist()
            assertTrue(decisions.isEmpty())
        }
}
