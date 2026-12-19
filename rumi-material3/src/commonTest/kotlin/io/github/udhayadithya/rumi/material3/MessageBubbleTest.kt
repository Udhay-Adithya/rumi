package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.MessageRole
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class MessageBubbleTest {
    @Test
    fun rendersDefaultRoleLabelsAndContent() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    Column {
                        MessageBubble(role = MessageRole.User) { Text(text = "User body") }
                        MessageBubble(role = MessageRole.Assistant) { Text(text = "Assistant body") }
                        MessageBubble(role = MessageRole.System) { Text(text = "System body") }
                        MessageBubble(role = MessageRole.Tool) { Text(text = "Tool body") }
                    }
                }
            }

            onNodeWithText("You").assertIsDisplayed()
            onNodeWithText("Assistant").assertIsDisplayed()
            onNodeWithText("System").assertIsDisplayed()
            onNodeWithText("Tool").assertIsDisplayed()
            onNodeWithText("User body").assertIsDisplayed()
            onNodeWithText("Assistant body").assertIsDisplayed()
            onNodeWithText("System body").assertIsDisplayed()
            onNodeWithText("Tool body").assertIsDisplayed()
        }

    @Test
    fun rendersAuthorTimestampAvatarAndSlots() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    MessageBubble(
                        role = MessageRole.User,
                        authorName = "Ada",
                        timestampLabel = "10:30",
                        avatar = { Text(text = "Avatar slot") },
                        actions = { Text(text = "Action slot") },
                    ) {
                        Text(text = "Body slot")
                    }
                }
            }

            onNodeWithText("Ada").assertIsDisplayed()
            onNodeWithText("You").assertDoesNotExist()
            onNodeWithText("10:30").assertIsDisplayed()
            onNodeWithText("Avatar slot").assertIsDisplayed()
            onNodeWithText("Body slot").assertIsDisplayed()
            onNodeWithText("Action slot").assertIsDisplayed()
        }

    @Test
    fun headerSlotReplacesDefaultMetaRow() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    MessageBubble(
                        role = MessageRole.Assistant,
                        authorName = "Ada",
                        header = { Text(text = "Custom header") },
                    ) {
                        Text(text = "Body slot")
                    }
                }
            }

            onNodeWithText("Custom header").assertIsDisplayed()
            onNodeWithText("Ada").assertDoesNotExist()
            onNodeWithText("Assistant").assertDoesNotExist()
            onNodeWithText("Body slot").assertIsDisplayed()
        }
}
