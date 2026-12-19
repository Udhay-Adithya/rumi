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
import io.github.udhayadithya.rumi.core.RumiConfig
import io.github.udhayadithya.rumi.core.Source
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class InlineCitationTest {
    @Test
    fun clickableCitationInvokesCallbackWithSource() =
        runComposeUiTest {
            val source = Source(id = "kotlin", title = "Kotlin docs", url = "https://kotlinlang.org")
            var clicked: Source? = null
            var clickCount = 0
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    InlineCitation(
                        index = 2,
                        source = source,
                        onClick = {
                            clicked = it
                            clickCount++
                        },
                    )
                }
            }

            onNodeWithText("[2]").assertIsDisplayed()
            onNodeWithContentDescription("Citation 2: Kotlin docs")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            runOnIdle {
                assertEquals(1, clickCount)
                assertEquals(source, clicked)
            }
        }

    @Test
    fun clickableCitationWithoutSourceUsesGenericDescription() =
        runComposeUiTest {
            var clickCount = 0
            setContent {
                RumiTheme(config = RumiConfig(hapticsEnabled = false)) {
                    InlineCitation(index = 3, onClick = { clickCount++ })
                }
            }

            onNodeWithContentDescription("Citation 3")
                .assertIsDisplayed()
                .performClick()
            runOnIdle { assertEquals(1, clickCount) }
        }

    @Test
    fun citationWithoutHandlerIsNotAButton() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    InlineCitation(index = 1)
                }
            }

            onNodeWithText("[1]").assertIsDisplayed()
            onNodeWithContentDescription("Citation 1")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        }
}
