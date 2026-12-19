package io.github.udhayadithya.rumi.material3

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CodeBlockTest {
    @Test
    fun rendersCodeHeaderLanguageAndLineCount() =
        runComposeUiTest {
            val code =
                """
                fun main() {
                    println("hi")
                }
                """.trimIndent()
            setContent {
                RumiTheme {
                    CodeBlock(code = code, language = "Kotlin")
                }
            }

            onNodeWithText("Kotlin").assertIsDisplayed()
            onNodeWithText("3 lines").assertIsDisplayed()
            onNodeWithText("fun main() {").assertIsDisplayed()
            onNodeWithText("    println(\"hi\")").assertIsDisplayed()
            onNodeWithText("}").assertIsDisplayed()
            onNodeWithContentDescription("Copy code").assertIsDisplayed()
        }

    @Test
    fun usesDefaultHeadingAndLineCount() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CodeBlock(code = "val answer = 42")
                }
            }

            onNodeWithText("Code").assertIsDisplayed()
            onNodeWithText("1 line").assertIsDisplayed()
            onNodeWithText("val answer = 42").assertIsDisplayed()
        }

    @Test
    fun titleWinsOverLanguageAndLanguageBecomesSupportingText() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CodeBlock(code = "val x = 1", language = "Kotlin", title = "Example")
                }
            }

            onNodeWithText("Example").assertIsDisplayed()
            onNodeWithText("Kotlin, 1 line").assertIsDisplayed()
            onNodeWithText("Kotlin").assertDoesNotExist()
        }

    @Test
    fun copyActionInvokesCallbackWithCode() =
        runComposeUiTest {
            val code = "println(\"copied\")"
            var copied: String? = null
            setContent {
                RumiTheme {
                    CodeBlock(code = code, onCopy = { copied = it })
                }
            }

            onNodeWithContentDescription("Copy code").performClick()
            runOnIdle { assertEquals(code, copied) }
        }

    @Test
    fun copyActionIsSafeWithoutCallback() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CodeBlock(code = "println(\"clipboard\")")
                }
            }

            onNodeWithContentDescription("Copy code").performClick()
            onNodeWithContentDescription("Copy code").assertIsDisplayed()
        }

    @Test
    fun collapsesLongCodeAndTogglesExpansion() =
        runComposeUiTest {
            val code = (1..20).joinToString("\n") { index -> "line-${index.toString().padStart(2, '0')}" }
            setContent {
                RumiTheme {
                    CodeBlock(code = code, maxCollapsedLines = 4)
                }
            }

            onNodeWithText("line-01").assertIsDisplayed()
            onNodeWithText("line-04").assertIsDisplayed()
            onNodeWithText("line-05").assertDoesNotExist()
            onNodeWithText("line-20").assertDoesNotExist()
            onNodeWithText("Show all")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
                .performClick()
            onNodeWithText("line-20").assertIsDisplayed()
            onNodeWithText("Show all").assertDoesNotExist()
            onNodeWithText("Collapse")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
                .performClick()
            onNodeWithText("line-20").assertDoesNotExist()
            onNodeWithText("Show all")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
                .assertIsDisplayed()
        }

    @Test
    fun initiallyExpandedShowsAllLinesAndCollapseControl() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CodeBlock(
                        code =
                            """
                            alpha
                            beta
                            gamma
                            delta
                            """.trimIndent(),
                        maxCollapsedLines = 2,
                        initiallyExpanded = true,
                    )
                }
            }

            onNodeWithText("delta").assertIsDisplayed()
            onNodeWithText("Show all").assertDoesNotExist()
            onNodeWithText("Collapse")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
                .assertIsDisplayed()
        }

    @Test
    fun nonPositiveCollapseLimitKeepsEveryLineVisible() =
        runComposeUiTest {
            val code = (1..14).joinToString("\n") { index -> "value-$index" }
            setContent {
                RumiTheme {
                    CodeBlock(code = code, maxCollapsedLines = 0)
                }
            }

            onNodeWithText("value-14").assertIsDisplayed()
            onNodeWithText("Show all").assertDoesNotExist()
            onNodeWithText("Collapse").assertDoesNotExist()
        }

    @Test
    fun customContentShowsWhenExpandedAndFallsBackWhenCollapsed() =
        runComposeUiTest {
            setContent {
                RumiTheme {
                    CodeBlock(
                        code =
                            """
                            one
                            two
                            three
                            four
                            """.trimIndent(),
                        maxCollapsedLines = 2,
                        content = { Text(text = "Highlighted body") },
                    )
                }
            }

            onNodeWithText("Highlighted body").assertDoesNotExist()
            onNodeWithText("one").assertIsDisplayed()
            onNodeWithText("three").assertDoesNotExist()
            onNodeWithText("Show all").performClick()
            onNodeWithText("Highlighted body").assertIsDisplayed()
            onNodeWithText("one").assertDoesNotExist()
        }
}
