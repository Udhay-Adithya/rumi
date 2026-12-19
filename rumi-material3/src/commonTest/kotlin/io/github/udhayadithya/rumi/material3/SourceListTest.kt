package io.github.udhayadithya.rumi.material3

import androidx.compose.ui.semantics.Role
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
class SourceListTest {
    @Test
    fun rendersSourcesWithResolvedDomainsAndSnippets() =
        runComposeUiTest {
            val sources =
                listOf(
                    Source(
                        id = "kotlin",
                        title = "Kotlin docs",
                        url = "https://kotlinlang.org/docs/home.html",
                        snippet = "Language reference",
                    ),
                    Source(
                        id = "compose",
                        title = "Compose guide",
                        url = "https://developer.android.com/jetpack/compose",
                        domain = "developer.android.com",
                        index = 4,
                    ),
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    SourceList(sources = sources)
                }
            }

            onNodeWithText("Sources").assertIsDisplayed()
            onNodeWithText("Kotlin docs").assertIsDisplayed()
            onNodeWithText("kotlinlang.org").assertIsDisplayed()
            onNodeWithText("Language reference").assertIsDisplayed()
            onNodeWithText("Compose guide").assertIsDisplayed()
            onNodeWithText("developer.android.com").assertIsDisplayed()
            onNodeWithText("4").assertIsDisplayed()
        }

    @Test
    fun clickableRowsInvokeCallbackAndHeaderTogglesCollapse() =
        runComposeUiTest {
            val source =
                Source(
                    id = "kotlin",
                    title = "Kotlin docs",
                    url = "https://kotlinlang.org/docs",
                )
            var clicked: Source? = null
            setContent {
                RumiTheme(config = testConfig()) {
                    SourceList(
                        sources = listOf(source),
                        onSourceClick = { clicked = it },
                    )
                }
            }

            onNodeWithContentDescription("Source 1: Kotlin docs, kotlinlang.org")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            runOnIdle { assertEquals(source, clicked) }

            onNodeWithText("Sources")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
                .performClick()
            onNodeWithContentDescription("Source 1: Kotlin docs, kotlinlang.org").assertDoesNotExist()
            onNodeWithText("Sources")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
                .performClick()
            onNodeWithContentDescription("Source 1: Kotlin docs, kotlinlang.org").assertIsDisplayed()
        }

    @Test
    fun rowsAreNotButtonsWithoutClickHandler() =
        runComposeUiTest {
            val source =
                Source(
                    id = "kotlin",
                    title = "Kotlin docs",
                    url = "https://kotlinlang.org/docs",
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    SourceList(sources = listOf(source))
                }
            }

            onNodeWithContentDescription("Source 1: Kotlin docs, kotlinlang.org").assertDoesNotExist()
            onNodeWithText("Kotlin docs")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
        }

    @Test
    fun initiallyCollapsedHidesRows() =
        runComposeUiTest {
            val source =
                Source(
                    id = "kotlin",
                    title = "Kotlin docs",
                    url = "https://kotlinlang.org/docs",
                )
            setContent {
                RumiTheme(config = testConfig()) {
                    SourceList(sources = listOf(source), initiallyExpanded = false)
                }
            }

            onNodeWithText("Sources")
                .assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            onNodeWithText("Kotlin docs").assertDoesNotExist()
        }

    @Test
    fun emptySourcesRenderNothing() =
        runComposeUiTest {
            setContent {
                RumiTheme(config = testConfig()) {
                    SourceList(sources = emptyList())
                }
            }

            onNodeWithText("Sources").assertDoesNotExist()
        }

    private fun testConfig(): RumiConfig = RumiConfig(animationsEnabled = false, hapticsEnabled = false)
}
