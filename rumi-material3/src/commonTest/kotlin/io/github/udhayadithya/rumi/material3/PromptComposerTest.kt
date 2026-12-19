package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.AttachmentKind
import io.github.udhayadithya.rumi.core.PromptAttachment
import io.github.udhayadithya.rumi.core.PromptComposerState
import io.github.udhayadithya.rumi.core.PromptSubmission
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PromptComposerTest {
    @Test
    fun typingAndSendingEmitsTrimmedSubmissionAndClearsState() =
        runComposeUiTest {
            val state = PromptComposerState()
            val submissions = mutableListOf<PromptSubmission>()
            setContent {
                RumiTheme {
                    PromptComposer(
                        state = state,
                        placeholder = "Message Rumi...",
                        onSend = { submission -> submissions += submission },
                    )
                }
            }

            onNodeWithText("Send").assertIsNotEnabled()
            onNodeWithContentDescription("Message input").performTextInput("  Summarize this thread  ")
            waitForIdle()
            onNodeWithText("Send").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(1, submissions.size)
            assertEquals("Summarize this thread", submissions.single().text)
            assertTrue(submissions.single().attachments.isEmpty())
            assertEquals("", state.text)
            onNodeWithText("Send").assertIsNotEnabled()
            onNodeWithText("Message Rumi...").assertIsDisplayed()
        }

    @Test
    fun whitespaceOnlyDraftKeepsSendDisabled() =
        runComposeUiTest {
            val state = PromptComposerState()
            var sends = 0
            setContent {
                RumiTheme {
                    PromptComposer(
                        state = state,
                        onSend = { sends += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Message input").performTextInput("   ")
            waitForIdle()

            onNodeWithText("Send").assertIsNotEnabled()
            assertEquals(0, sends)
        }

    @Test
    fun streamingShowsStopButtonAndInvokesOnStop() =
        runComposeUiTest {
            val state = PromptComposerState(initialText = "Draft while streaming")
            var stops = 0
            setContent {
                RumiTheme {
                    PromptComposer(
                        state = state,
                        isStreaming = true,
                        onStop = { stops += 1 },
                        onAttachClick = {},
                    )
                }
            }

            onNodeWithText("Send").assertDoesNotExist()
            onNodeWithContentDescription("Stop generating").assertIsDisplayed()
            onNodeWithText("Stop").assertIsEnabled().performClick()
            waitForIdle()

            assertEquals(1, stops)
            onNodeWithContentDescription("Message input").assertIsNotEnabled()
            onNodeWithContentDescription("Add attachment").assertIsNotEnabled()
        }

    @Test
    fun streamingWithoutOnStopKeepsSendVisibleButDisabled() =
        runComposeUiTest {
            val state = PromptComposerState(initialText = "Hello")
            setContent {
                RumiTheme {
                    PromptComposer(
                        state = state,
                        isStreaming = true,
                    )
                }
            }

            onNodeWithContentDescription("Stop generating").assertDoesNotExist()
            onNodeWithText("Send").assertIsDisplayed().assertIsNotEnabled()
        }

    @Test
    fun stagedAttachmentsRenderAndCanBeRemoved() =
        runComposeUiTest {
            val state = PromptComposerState()
            state.addAttachment(
                PromptAttachment(
                    id = "a1",
                    name = "notes.md",
                    mediaType = "text/markdown",
                    sizeLabel = "12 KB",
                ),
            )
            state.addAttachment(
                PromptAttachment(
                    id = "a2",
                    name = "diagram.png",
                    mediaType = "image/png",
                    kind = AttachmentKind.Image,
                ),
            )
            setContent {
                RumiTheme {
                    PromptComposer(state = state)
                }
            }

            onNodeWithContentDescription("Attachment: notes.md").assertIsDisplayed()
            onNodeWithContentDescription("Attachment: diagram.png").assertIsDisplayed()
            onNodeWithText("12 KB").assertIsDisplayed()
            onNodeWithText("image/png").assertIsDisplayed()

            onNodeWithContentDescription("Remove notes.md").assertIsDisplayed().performClick()
            waitForIdle()

            assertEquals(listOf("a2"), state.attachments.map { it.id })
            onNodeWithContentDescription("Attachment: notes.md").assertDoesNotExist()
            onNodeWithContentDescription("Attachment: diagram.png").assertIsDisplayed()
        }

    @Test
    fun attachButtonAndContentSlotsRenderAndInvokeCallback() =
        runComposeUiTest {
            var attaches = 0
            setContent {
                RumiTheme {
                    PromptComposer(
                        onAttachClick = { attaches += 1 },
                        leadingContent = { Text(text = "Lead slot") },
                        trailingContent = { Text(text = "Trail slot") },
                    )
                }
            }

            onNodeWithText("Lead slot").assertIsDisplayed()
            onNodeWithText("Trail slot").assertIsDisplayed()
            onNodeWithText("Attach").assertIsDisplayed()
            onNodeWithContentDescription("Add attachment").assertIsDisplayed().performClick()
            waitForIdle()

            assertEquals(1, attaches)
        }

    @Test
    fun disabledComposerDisablesInputSendAndAttach() =
        runComposeUiTest {
            val state = PromptComposerState(initialText = "Ready to send")
            var sends = 0
            setContent {
                RumiTheme {
                    PromptComposer(
                        state = state,
                        enabled = false,
                        onSend = { sends += 1 },
                        onAttachClick = {},
                    )
                }
            }

            onNodeWithContentDescription("Message input").assertIsNotEnabled()
            onNodeWithText("Send").assertIsNotEnabled()
            onNodeWithContentDescription("Add attachment").assertIsNotEnabled()
            assertEquals(0, sends)
        }
}
