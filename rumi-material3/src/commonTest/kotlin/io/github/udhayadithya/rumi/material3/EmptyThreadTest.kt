package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.udhayadithya.rumi.core.PromptSuggestion
import io.github.udhayadithya.rumi.core.RumiConfig
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EmptyThreadTest {
    @Test
    fun rendersTitleDescriptionLeadingSlotAndSuggestions() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    EmptyThread(
                        description = "Ask a question or pick a starting point.",
                        suggestions =
                            listOf(
                                PromptSuggestion(id = "one", label = "Draft an email"),
                                PromptSuggestion(id = "two", label = "Explain a concept"),
                            ),
                        leadingContent = { Text(text = "Leading slot") },
                    )
                }
            }

            onNodeWithText("How can I help?", useUnmergedTree = true)
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
            onNodeWithText("Ask a question or pick a starting point.").assertIsDisplayed()
            onNodeWithText("Leading slot").assertIsDisplayed()
            onNodeWithText("Draft an email").assertIsDisplayed()
            onNodeWithText("Explain a concept").assertIsDisplayed()
        }

    @Test
    fun suggestionClickInvokesCallback() =
        runComposeUiTest {
            val suggestion = PromptSuggestion(id = "draft", label = "Draft an email")
            var clicked: PromptSuggestion? = null
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    EmptyThread(
                        title = "Start a thread",
                        suggestions = listOf(suggestion),
                        onSuggestionClick = { clicked = it },
                    )
                }
            }

            onNodeWithText("Start a thread", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("Draft an email").assertIsDisplayed().performClick()
            runOnIdle { assertEquals(suggestion, clicked) }
        }
}
