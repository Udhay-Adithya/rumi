package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.AttachmentKind
import io.github.udhayadithya.rumi.core.PromptAttachment
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AttachmentChipTest {
    @Test
    fun rendersAttachmentAndInvokesRemoveCallback() =
        runComposeUiTest {
            val attachment =
                PromptAttachment(
                    id = "a1",
                    name = "report.pdf",
                    mediaType = "application/pdf",
                    sizeLabel = "1.2 MB",
                    kind = AttachmentKind.Document,
                )
            var removals = 0
            setContent {
                RumiTheme {
                    AttachmentChip(
                        attachment = attachment,
                        onRemove = { removals += 1 },
                    )
                }
            }

            onNodeWithContentDescription("Attachment: report.pdf").assertIsDisplayed()
            onNodeWithText("report.pdf").assertIsDisplayed()
            onNodeWithText("1.2 MB").assertIsDisplayed()
            onNodeWithText("application/pdf").assertDoesNotExist()
            onNodeWithText("Document").assertDoesNotExist()
            onNodeWithText("Remove").assertIsDisplayed()

            onNodeWithContentDescription("Remove report.pdf").assertIsDisplayed().performClick()
            waitForIdle()

            assertEquals(1, removals)
        }

    @Test
    fun secondaryLabelFallsBackToMediaTypeThenKind() =
        runComposeUiTest {
            val mediaAttachment =
                PromptAttachment(
                    id = "a2",
                    name = "diagram.png",
                    mediaType = "image/png",
                    kind = AttachmentKind.Image,
                )
            val kindAttachment =
                PromptAttachment(
                    id = "a3",
                    name = "voice-note",
                    kind = AttachmentKind.Audio,
                )
            setContent {
                RumiTheme {
                    Column {
                        AttachmentChip(attachment = mediaAttachment)
                        AttachmentChip(attachment = kindAttachment)
                    }
                }
            }

            onNodeWithText("diagram.png").assertIsDisplayed()
            onNodeWithText("image/png").assertIsDisplayed()
            onNodeWithText("Image").assertDoesNotExist()
            onNodeWithText("voice-note").assertIsDisplayed()
            onNodeWithText("Audio").assertIsDisplayed()
        }

    @Test
    fun removeActionIsHiddenWithoutCallback() =
        runComposeUiTest {
            val attachment =
                PromptAttachment(
                    id = "a4",
                    name = "summary.txt",
                    kind = AttachmentKind.File,
                )
            setContent {
                RumiTheme {
                    AttachmentChip(attachment = attachment)
                }
            }

            onNodeWithContentDescription("Attachment: summary.txt").assertIsDisplayed()
            onNodeWithText("File").assertIsDisplayed()
            onNodeWithText("Remove").assertDoesNotExist()
            onNodeWithContentDescription("Remove summary.txt").assertDoesNotExist()
        }
}
