package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.PromptSuggestion
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SuggestionChipsTest {
    @Test
    fun rendersTitleAndInvokesCallbackOnClick() =
        runComposeUiTest {
            val suggestions =
                listOf(
                    PromptSuggestion(id = "summarize", label = "Summarize"),
                    PromptSuggestion(id = "explain", label = "Explain"),
                )
            var clicked: PromptSuggestion? = null
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    SuggestionChips(
                        suggestions = suggestions,
                        title = "Try asking",
                        onSuggestionClick = { clicked = it },
                    )
                }
            }

            onNodeWithText("Try asking").assertIsDisplayed()
            onNodeWithText("Summarize").assertIsDisplayed().performClick()
            onNodeWithText("Explain").assertIsDisplayed()
            runOnIdle { assertEquals(suggestions[0], clicked) }
        }

    @Test
    fun nonScrollableChipsWrapAndInvokeCallback() =
        runComposeUiTest {
            val suggestions =
                listOf(
                    PromptSuggestion(id = "first", label = "First suggestion"),
                    PromptSuggestion(id = "second", label = "Second suggestion"),
                    PromptSuggestion(id = "third", label = "Third suggestion"),
                    PromptSuggestion(id = "fourth", label = "Fourth suggestion"),
                )
            var clicked: PromptSuggestion? = null
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    SuggestionChips(
                        suggestions = suggestions,
                        onSuggestionClick = { clicked = it },
                        scrollable = false,
                    )
                }
            }

            onNodeWithText("Fourth suggestion").assertIsDisplayed().performClick()
            runOnIdle { assertEquals(suggestions[3], clicked) }
        }

    @Test
    fun emptySuggestionsRenderNothing() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    SuggestionChips(
                        suggestions = emptyList(),
                        title = "Try asking",
                        onSuggestionClick = {},
                    )
                }
            }

            onNodeWithText("Try asking").assertDoesNotExist()
            onNodeWithText("Summarize").assertDoesNotExist()
        }
}
