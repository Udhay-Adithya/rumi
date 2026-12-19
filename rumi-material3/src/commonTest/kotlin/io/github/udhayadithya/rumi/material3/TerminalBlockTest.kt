package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TerminalBlockTest {
    @Test
    fun rendersTitleCommandOutputAndCopyAction() =
        runComposeUiTest {
            var copied: String? = null
            setContent {
                RumiTheme {
                    TerminalBlock(
                        output = "hello\nworld",
                        command = "echo hello",
                        title = "Build log",
                        onCopy = { copied = it },
                    )
                }
            }

            onNodeWithText("Build log").assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            onNodeWithText("\$ echo hello").assertIsDisplayed()
            onNodeWithText("hello\nworld").assertIsDisplayed()
            onNodeWithContentDescription("Copy terminal output")
                .assertIsDisplayed()
                .performClick()
            runOnIdle { assertEquals("hello\nworld", copied) }
        }

    @Test
    fun usesDefaultTitleAndCustomPrompt() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TerminalBlock(output = "ok", command = "ls", prompt = ">")
                }
            }

            onNodeWithText("Terminal").assertIsDisplayed()
            onNodeWithText("> ls").assertIsDisplayed()
            onNodeWithText("ok").assertIsDisplayed()
        }

    @Test
    fun completedShowsExitCodeWhenProvided() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TerminalBlock(output = "done", status = ActivityStatus.Completed, exitCode = 0)
                }
            }

            onNodeWithText("Exit 0").assertIsDisplayed()
            onNodeWithText("Done").assertDoesNotExist()
        }

    @Test
    fun completedShowsNonZeroExitCode() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TerminalBlock(output = "warning", status = ActivityStatus.Completed, exitCode = 1)
                }
            }

            onNodeWithText("Exit 1").assertIsDisplayed()
        }

    @Test
    fun failedRunShowsFailedAndNoOutputForBlankOutput() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TerminalBlock(output = "   ", status = ActivityStatus.Failed)
                }
            }

            onNodeWithText("Failed").assertIsDisplayed()
            onNodeWithText("No output").assertIsDisplayed()
        }

    @Test
    fun inProgressShowsRunningWithStaticProgressWhenAnimationsDisabled() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(animationsEnabled = false, hapticsEnabled = false)) {
                    TerminalBlock(output = "", status = ActivityStatus.InProgress)
                }
            }

            onNodeWithText("Running").assertIsDisplayed()
            onNodeWithText("No output").assertIsDisplayed()
        }

    @Test
    fun outputContentSlotReplacesDefaultOutput() =
        runComposeUiTest {
            var copied: String? = null
            setContent {
                RumiTheme {
                    TerminalBlock(
                        output = "raw output",
                        command = "run",
                        onCopy = { copied = it },
                        outputContent = { Text(text = "Styled output") },
                    )
                }
            }

            onNodeWithText("Styled output").assertIsDisplayed()
            onNodeWithText("raw output").assertDoesNotExist()
            onNodeWithContentDescription("Copy terminal output").performClick()
            runOnIdle { assertEquals("raw output", copied) }
        }

    @Test
    fun copyActionIsSafeWithoutCallback() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    TerminalBlock(output = "only output")
                }
            }

            onNodeWithContentDescription("Copy terminal output").performClick()
            onNodeWithContentDescription("Copy terminal output").assertIsDisplayed()
        }
}
