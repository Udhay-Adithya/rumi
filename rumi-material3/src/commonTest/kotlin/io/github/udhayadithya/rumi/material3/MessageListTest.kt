package io.github.udhayadithya.rumi.material3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.MessageListState
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MessageListTest {
    @Test
    fun rendersItemsAndReportsItemCount() =
        runComposeUiTest {
            val state = MessageListState()
            setContent {
                RumiTheme(config = testConfig()) {
                    MessageList(itemCount = 3, state = state, modifier = Modifier.fillMaxSize()) {
                        items(3) { index -> Text(text = "Item $index") }
                    }
                }
            }

            waitForIdle()
            onNodeWithContentDescription("Conversation").assertIsDisplayed()
            onNodeWithText("Item 0").assertIsDisplayed()
            onNodeWithText("Item 1").assertIsDisplayed()
            onNodeWithText("Item 2").assertIsDisplayed()
            runOnIdle { assertEquals(3, state.itemCount) }
        }

    @Test
    fun showsEmptyContentWhenThereAreNoItems() =
        runComposeUiTest {
            val state = MessageListState()
            setContent {
                RumiTheme(config = testConfig()) {
                    MessageList(
                        itemCount = 0,
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                        emptyContent = { Text(text = "Nothing here yet") },
                    ) {}
                }
            }

            waitForIdle()
            onNodeWithText("Nothing here yet").assertIsDisplayed()
            onNodeWithContentDescription("Conversation").assertIsDisplayed()
            runOnIdle { assertEquals(0, state.itemCount) }
        }

    @Test
    fun followsNewestItemWhenPinnedAndItemsGrow() =
        runComposeUiTest {
            val state = MessageListState()
            val count = mutableStateOf(3)
            setContent {
                RumiTheme(config = testConfig()) {
                    MessageList(
                        itemCount = count.value,
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(count.value) { index ->
                            Box(modifier = Modifier.fillMaxWidth().height(96.dp)) {
                                Text(text = "Entry $index")
                            }
                        }
                    }
                }
            }

            waitForIdle()
            onNodeWithText("Entry 2").assertIsDisplayed()
            runOnIdle { count.value = 20 }
            waitForIdle()
            onNodeWithText("Entry 19").assertIsDisplayed()
            runOnIdle {
                assertTrue(state.isPinnedToBottom)
                assertEquals(20, state.itemCount)
            }
        }

    @Test
    fun staysPinnedWhenStreamingContentGrowsBeyondTheViewport() =
        runComposeUiTest {
            val state = MessageListState()
            val version = mutableStateOf(0)
            setContent {
                RumiTheme(config = testConfig()) {
                    MessageList(
                        itemCount = 1,
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                        contentVersion = version.value,
                        isStreaming = true,
                    ) {
                        item {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(if (version.value == 0) 120.dp else 2_400.dp),
                            ) {
                                Text(text = "Start of response")
                                Text(
                                    text = "End of long response",
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart),
                                )
                            }
                        }
                    }
                }
            }

            waitForIdle()
            onNodeWithText("End of long response").assertIsDisplayed()
            runOnIdle { version.value = 1 }
            waitForIdle()
            onNodeWithText("End of long response").assertIsDisplayed()
            runOnIdle { version.value = 2 }
            waitForIdle()
            onNodeWithText("End of long response").assertIsDisplayed()
            runOnIdle { assertTrue(state.isPinnedToBottom) }
        }

    @Test
    fun jumpButtonAppearsAfterScrollingUpAndReturnsToLatest() =
        runComposeUiTest {
            val state = MessageListState()
            val version = mutableStateOf(0)
            setContent {
                RumiTheme(config = testConfig()) {
                    MessageList(
                        itemCount = 20,
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                        contentVersion = version.value,
                    ) {
                        items(20) { index ->
                            Box(modifier = Modifier.fillMaxWidth().height(96.dp)) {
                                Text(text = "Row $index")
                            }
                        }
                    }
                }
            }

            waitForIdle()
            onNodeWithText("Row 19").assertIsDisplayed()
            onNodeWithText("Jump to latest").assertDoesNotExist()
            onNodeWithText("New messages").assertDoesNotExist()

            runOnIdle { state.onUserScrolled(canScrollForward = true) }
            waitForIdle()
            onNodeWithText("Jump to latest").assertIsDisplayed()

            runOnIdle { version.value = 1 }
            waitForIdle()
            onNodeWithText("New messages").assertIsDisplayed()
            onNodeWithText("New messages").performClick()
            waitForIdle()

            onNodeWithText("New messages").assertDoesNotExist()
            onNodeWithText("Jump to latest").assertDoesNotExist()
            onNodeWithText("Row 19").assertIsDisplayed()
            runOnIdle {
                assertTrue(state.isPinnedToBottom)
                assertFalse(state.hasUnreadContent)
            }
        }

    private fun testConfig(): RumiConfig = RumiConfig(animationsEnabled = false, hapticsEnabled = false)
}
