package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.Checkpoint
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CheckpointDividerTest {
    private val checkpoint =
        Checkpoint(
            id = "cp-1",
            label = "Before refactor",
            messageId = "m-4",
            messageIndex = 4,
            timestampLabel = "10:42",
        )

    @Test
    fun staticDividerWithoutActionsShowsPillAndTimestamp() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CheckpointDivider(checkpoint = checkpoint)
                }
            }

            onNodeWithText("Checkpoint: Before refactor")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            onNodeWithText("10:42").assertIsDisplayed()
            onNodeWithText("Restore").assertDoesNotExist()
            onNodeWithText("Fork").assertDoesNotExist()
            onNodeWithContentDescription("Checkpoint: Before refactor").assertDoesNotExist()
        }

    @Test
    fun pillTogglesActionsAndInvokesCallbacks() =
        runComposeUiTest {
            var restored = 0
            var forked = 0
            setContent {
                RumiTheme {
                    CheckpointDivider(
                        checkpoint = checkpoint,
                        onRestore = { restored += 1 },
                        onFork = { forked += 1 },
                    )
                }
            }

            onNodeWithText("Restore").assertDoesNotExist()
            onNodeWithContentDescription("Checkpoint: Before refactor")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
                .performClick()
            onNodeWithContentDescription("Checkpoint: Before refactor")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onNodeWithText("Restore").assertIsDisplayed().performClick()
            onNodeWithText("Fork").assertIsDisplayed().performClick()
            runOnIdle {
                assertEquals(1, restored)
                assertEquals(1, forked)
            }
            onNodeWithContentDescription("Checkpoint: Before refactor").performClick()
            onNodeWithContentDescription("Checkpoint: Before refactor")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("Restore").assertDoesNotExist()
            onNodeWithText("Fork").assertDoesNotExist()
        }

    @Test
    fun animationsDisabledTogglesImmediately() =
        runComposeUiTest {
            var restored = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    CheckpointDivider(
                        checkpoint = checkpoint,
                        onRestore = { restored += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Checkpoint: Before refactor").performClick()
            onNodeWithText("Restore").assertIsDisplayed().performClick()
            onNodeWithText("Fork").assertDoesNotExist()
            runOnIdle { assertEquals(1, restored) }
            onNodeWithContentDescription("Checkpoint: Before refactor").performClick()
            onNodeWithText("Restore").assertDoesNotExist()
        }

    @Test
    fun forkOnlyDividerOmitsRestoreAction() =
        runComposeUiTest {
            var forked = 0
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false)) {
                    CheckpointDivider(
                        checkpoint = checkpoint,
                        onFork = { forked += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Checkpoint: Before refactor").performClick()
            onNodeWithText("Restore").assertDoesNotExist()
            onNodeWithText("Fork").assertIsDisplayed().performClick()
            runOnIdle { assertEquals(1, forked) }
        }
}
