package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MessageActionsTest {
    @Test
    fun showsOnlyEnabledActionsAndInvokesCallbacks() =
        runComposeUiTest {
            var copied = 0
            var liked = 0
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    MessageActions(
                        canCopy = true,
                        canLike = true,
                        onCopy = { copied++ },
                        onLike = { liked++ },
                    )
                }
            }

            onNodeWithText("Copy").assertIsDisplayed().performClick()
            onNodeWithText("Like").assertIsDisplayed().performClick()
            onNodeWithText("Retry").assertDoesNotExist()
            onNodeWithText("Dislike").assertDoesNotExist()
            onNodeWithText("Share").assertDoesNotExist()
            runOnIdle {
                assertEquals(1, copied)
                assertEquals(1, liked)
            }
        }

    @Test
    fun invokesRetryDislikeAndShareCallbacks() =
        runComposeUiTest {
            val calls = mutableListOf<String>()
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    MessageActions(
                        canRetry = true,
                        canDislike = true,
                        canShare = true,
                        onRetry = { calls += "retry" },
                        onDislike = { calls += "dislike" },
                        onShare = { calls += "share" },
                    )
                }
            }

            onNodeWithText("Retry").assertIsDisplayed().performClick()
            onNodeWithText("Dislike").assertIsDisplayed().performClick()
            onNodeWithText("Share").assertIsDisplayed().performClick()
            runOnIdle { assertEquals(listOf("retry", "dislike", "share"), calls) }
        }

    @Test
    fun rendersNoActionsWhenAllFlagsAreDisabled() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    MessageActions(canCopy = false)
                }
            }

            onNodeWithText("Copy").assertDoesNotExist()
            onNodeWithText("Retry").assertDoesNotExist()
            onNodeWithText("Like").assertDoesNotExist()
            onNodeWithText("Dislike").assertDoesNotExist()
            onNodeWithText("Share").assertDoesNotExist()
        }
}
